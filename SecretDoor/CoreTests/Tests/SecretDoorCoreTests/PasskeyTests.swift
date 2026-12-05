import CryptoKit
import XCTest
@testable import SecretDoorCore

final class PasskeyTests: XCTestCase {
    func testRegistrationAndSignInVerify() throws {
        let made = PasskeyView.register(rpId: "example.com", userName: "alice", userHandle: Data("u1".utf8))
        XCTAssertEqual(made.credentialId.count, 16)
        XCTAssertEqual(made.passkey.credentialIdData, made.credentialId)
        XCTAssertEqual(made.passkey.userHandleData, Data("u1".utf8))

        // The public key a website reads from the attestation object verifies later sign-ins.
        let object = [UInt8](made.attestationObject)
        let x = Data(object[(object.count - 67)..<(object.count - 35)])
        let y = Data(object[(object.count - 32)...])
        let publicKey = try P256.Signing.PublicKey(rawRepresentation: x + y)

        let clientDataHash = Crypto.sha256(Data("challenge".utf8))
        let assertion = try made.passkey.sign(clientDataHash: clientDataHash)
        XCTAssertEqual(assertion.authenticatorData.count, 37)
        XCTAssertEqual(assertion.authenticatorData.prefix(32), Crypto.sha256(Data("example.com".utf8)))
        XCTAssertEqual(assertion.authenticatorData[32], 0x1D)
        XCTAssertNil(assertion.updated)
        let signature = try P256.Signing.ECDSASignature(derRepresentation: assertion.signature)
        XCTAssertTrue(publicKey.isValidSignature(signature, for: assertion.authenticatorData + clientDataHash))
    }

    func testCborHeads() {
        XCTAssertEqual(CBOR.int(-7).encoded, Data([0x26]))
        XCTAssertEqual(CBOR.bytes(Data(repeating: 0, count: 32)).encoded.prefix(2), Data([0x58, 0x20]))
        XCTAssertEqual(CBOR.text("fmt").encoded, Data([0x63, 0x66, 0x6d, 0x74]))
    }

    func testAPkcs8KeyMadeElsewhereWorks() throws {
        // PKCS#8 P-256 key without the optional public key, as other tools write it.
        let key = P256.Signing.PrivateKey()
        var der = Data([0x30, 0x41, 0x02, 0x01, 0x00, 0x30, 0x13, 0x06, 0x07, 0x2A, 0x86, 0x48, 0xCE, 0x3D, 0x02, 0x01,
                        0x06, 0x08, 0x2A, 0x86, 0x48, 0xCE, 0x3D, 0x03, 0x01, 0x07, 0x04, 0x27, 0x30, 0x25, 0x02, 0x01, 0x01, 0x04, 0x20])
        der.append(key.rawRepresentation)
        let passkey = PasskeyView(credentialId: "b64.AQID", keyValue: der.base64URL, rpId: "example.com")
        XCTAssertEqual(passkey.credentialIdData, Data([1, 2, 3]))
        XCTAssertNoThrow(try passkey.sign(clientDataHash: Data(repeating: 7, count: 32)))
    }

    func testPasskeysAreEncryptedKeptAndRemovable() throws {
        let userKey = try SymmetricKey64(data: Crypto.randomBytes(64))
        var view = CipherView(type: .login)
        view.name = "Example"
        view.login.passkeys = [PasskeyView.register(rpId: "example.com", userName: "alice", userHandle: Data([9])).passkey]
        let record = try CipherCrypto.encrypt(view, original: nil, userKey: userKey)
        let stored = try XCTUnwrap(record["login"]?["fido2Credentials"]?.arrayValue?.first)
        XCTAssertTrue(try XCTUnwrap(stored["rpId"]?.stringValue).hasPrefix("2."))

        var read = try XCTUnwrap(CipherCrypto.decrypt(record, userKey: userKey))
        XCTAssertEqual(read.login.passkeys.first?.userName, "alice")
        XCTAssertEqual(read.login.passkeys.first?.keyValue, view.login.passkeys.first?.keyValue)
        let again = try CipherCrypto.encrypt(read, original: record, userKey: userKey)
        XCTAssertEqual(again["login"]?["fido2Credentials"], record["login"]?["fido2Credentials"])

        read.login.passkeys = []
        let removed = try CipherCrypto.encrypt(read, original: record, userKey: userKey)
        XCTAssertEqual(removed["login"]?["fido2Credentials"]?.isNull, true)
    }
}
