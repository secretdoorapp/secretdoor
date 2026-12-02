import Foundation

/// Unlocking with a PIN. The vault's user key is encrypted with a key made from the PIN
/// (Argon2id) and the result is kept in this device's Keychain. After `maxFailures` wrong
/// attempts the PIN is erased and the master password is needed again.
nonisolated enum PinUnlock {
    static let minLength = 4
    static let maxLength = 12
    static let maxFailures = 5

    enum PinError: Error, LocalizedError {
        case wrong(remaining: Int)
        case erased
        case missing

        var errorDescription: String? {
            switch self {
            case let .wrong(remaining):
                return String(localized: "Wrong PIN. \(remaining) attempts left.")
            case .erased:
                return String(localized: "Too many wrong PINs. The PIN was removed; unlock with your master password.")
            case .missing:
                return String(localized: "No PIN is set. Unlock with your master password.")
            }
        }
    }

    private static func key(pin: String, salt: Data) throws -> SymmetricKey64 {
        let bytes = Argon2id.hash(
            password: Data(pin.utf8), salt: salt,
            iterations: 3, memoryKiB: 64 * 1024, parallelism: 4, length: 64
        )
        return try SymmetricKey64(data: bytes)
    }

    static func set(pin: String, userKey: SymmetricKey64, userId: String) throws {
        let salt = Crypto.randomBytes(16)
        let blob = try salt + EncArrayBuffer.encrypt(userKey.data, key: key(pin: pin, salt: salt))
        try Keychain.storePin(blob, userId: userId)
    }

    static func unlock(pin: String, userId: String) throws -> SymmetricKey64 {
        guard let blob = Keychain.readPin(userId: userId), blob.count > 16 else { throw PinError.missing }
        let salt = blob.prefix(16)
        do {
            let data = try EncArrayBuffer.decrypt(blob.dropFirst(16), key: key(pin: pin, salt: Data(salt)))
            let userKey = try SymmetricKey64(data: data)
            Keychain.setPinFailures(0, userId: userId)
            return userKey
        } catch {
            let failures = Keychain.pinFailures(userId: userId) + 1
            if failures >= maxFailures {
                Keychain.deletePin(userId: userId)
                throw PinError.erased
            }
            Keychain.setPinFailures(failures, userId: userId)
            throw PinError.wrong(remaining: maxFailures - failures)
        }
    }
}
