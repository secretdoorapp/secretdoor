import CryptoKit
import Foundation

/// A passkey of a login, in the same format as SecretDoor for Android (Bitwarden's
/// `fido2Credentials`), so a passkey made on one works on the other after a backup is moved.
nonisolated public struct PasskeyView: Hashable, Sendable, Identifiable {
    /// A UUID, or `b64.` followed by base64url for other ids.
    public var credentialId: String
    public var keyType = "public-key"
    public var keyAlgorithm = "ECDSA"
    public var keyCurve = "P-256"
    /// The private key: PKCS#8, base64url.
    public var keyValue: String
    /// The website (relying party) the passkey belongs to.
    public var rpId: String
    public var rpName: String?
    /// base64url.
    public var userHandle: String?
    public var userName: String?
    public var userDisplayName: String?
    public var counter = "0"
    public var discoverable = "true"
    public var creationDate = Date()
    /// The stored, encrypted record of an existing passkey; kept as it is when the item is saved.
    var record: JSONValue?

    public var id: String { credentialId }

    /// The credential id as the bytes websites see.
    public var credentialIdData: Data? {
        if credentialId.hasPrefix("b64.") { return Data(base64Flexible: String(credentialId.dropFirst(4))) }
        guard let uuid = UUID(uuidString: credentialId) else { return nil }
        return withUnsafeBytes(of: uuid.uuid) { Data($0) }
    }

    public var userHandleData: Data? { userHandle.flatMap { Data(base64Flexible: $0) } }

    private var privateKey: P256.Signing.PrivateKey? {
        guard keyAlgorithm == "ECDSA", keyCurve == "P-256", let der = Data(base64Flexible: keyValue) else { return nil }
        return try? P256.Signing.PrivateKey(derRepresentation: der)
    }

    // MARK: WebAuthn

    public enum PasskeyError: Error { case unusableKey }

    /// The authenticator identifier Android uses (Bitwarden's), so websites name both the same.
    static let aaguid = UUID(uuidString: "d548826e-79b4-db40-a3d8-11116f7e8349")!

    private struct Flags {
        static let userPresent: UInt8 = 0x01
        static let userVerified: UInt8 = 0x04
        /// The passkey can be backed up, and is (it is part of the vault's backups).
        static let backupEligible: UInt8 = 0x08
        static let backedUp: UInt8 = 0x10
        static let attestedData: UInt8 = 0x40
    }

    private static func authenticatorData(rpId: String, extraFlags: UInt8 = 0, counter: UInt32) -> Data {
        var data = Crypto.sha256(Data(rpId.utf8))
        data.append(Flags.userPresent | Flags.userVerified | Flags.backupEligible | Flags.backedUp | extraFlags)
        data.append(contentsOf: withUnsafeBytes(of: counter.bigEndian) { Array($0) })
        return data
    }

    public struct Registration {
        public let passkey: PasskeyView
        public let credentialId: Data
        public let attestationObject: Data
    }

    /// Makes a new ES256 passkey. The caller must have verified the user (unlocked the vault).
    public static func register(rpId: String, userName: String, userHandle: Data) -> Registration {
        let key = P256.Signing.PrivateKey()
        let uuid = UUID()
        let credentialId = withUnsafeBytes(of: uuid.uuid) { Data($0) }
        let passkey = PasskeyView(
            credentialId: uuid.uuidString.lowercased(),
            keyValue: key.derRepresentation.base64URL,
            rpId: rpId,
            rpName: rpId,
            userHandle: userHandle.base64URL,
            userName: userName,
            userDisplayName: userName
        )
        let publicKey = key.publicKey.rawRepresentation
        let coseKey = CBOR.map([
            (.int(1), .int(2)),  // key type: EC2
            (.int(3), .int(-7)),  // algorithm: ES256
            (.int(-1), .int(1)),  // curve: P-256
            (.int(-2), .bytes(Data(publicKey.prefix(32)))),
            (.int(-3), .bytes(Data(publicKey.suffix(32)))),
        ])
        var data = authenticatorData(rpId: rpId, extraFlags: Flags.attestedData, counter: 0)
        data.append(withUnsafeBytes(of: aaguid.uuid) { Data($0) })
        data.append(contentsOf: [0, UInt8(credentialId.count)])
        data.append(credentialId)
        data.append(coseKey.encoded)
        let attestation = CBOR.map([
            (.text("fmt"), .text("none")),
            (.text("attStmt"), .map([])),
            (.text("authData"), .bytes(data)),
        ])
        return Registration(passkey: passkey, credentialId: credentialId, attestationObject: attestation.encoded)
    }

    public struct Assertion {
        public let authenticatorData: Data
        public let signature: Data
        /// The passkey with its signature counter advanced, when it uses one (save it).
        public let updated: PasskeyView?
    }

    /// Signs a website's sign-in request. The caller must have verified the user.
    public func sign(clientDataHash: Data) throws -> Assertion {
        guard let key = privateKey else { throw PasskeyError.unusableKey }
        // Passkeys made by SecretDoor keep the counter at zero, as synced passkeys do.
        var updated: PasskeyView?
        var next: UInt32 = 0
        if let current = UInt32(counter), current > 0, current < .max {
            next = current + 1
            var copy = self
            copy.counter = String(next)
            copy.record = nil
            updated = copy
        }
        let data = Self.authenticatorData(rpId: rpId, counter: next)
        let signature = try key.signature(for: data + clientDataHash)
        return Assertion(authenticatorData: data, signature: signature.derRepresentation, updated: updated)
    }
}

nonisolated extension Data {
    /// base64url without padding.
    public var base64URL: String {
        base64EncodedString()
            .replacingOccurrences(of: "+", with: "-")
            .replacingOccurrences(of: "/", with: "_")
            .replacingOccurrences(of: "=", with: "")
    }
}

/// Just enough CBOR (RFC 8949) to write WebAuthn attestation objects and COSE keys.
nonisolated indirect enum CBOR {
    case int(Int)
    case bytes(Data)
    case text(String)
    case map([(CBOR, CBOR)])

    var encoded: Data {
        switch self {
        case let .int(value):
            return value >= 0 ? Self.head(0, value) : Self.head(1, -1 - value)
        case let .bytes(data):
            return Self.head(2, data.count) + data
        case let .text(string):
            return Self.head(3, string.utf8.count) + Data(string.utf8)
        case let .map(pairs):
            return pairs.reduce(Self.head(5, pairs.count)) { $0 + $1.0.encoded + $1.1.encoded }
        }
    }

    private static func head(_ major: UInt8, _ value: Int) -> Data {
        let type = major << 5
        switch value {
        case ..<24: return Data([type | UInt8(value)])
        case ..<0x100: return Data([type | 24, UInt8(value)])
        case ..<0x10000: return Data([type | 25, UInt8(value >> 8), UInt8(value & 0xff)])
        default: return Data([type | 26] + withUnsafeBytes(of: UInt32(value).bigEndian) { Array($0) })
        }
    }
}
