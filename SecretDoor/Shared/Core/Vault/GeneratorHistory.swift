import Foundation

/// A password or passphrase the generator produced.
nonisolated public struct GeneratedPassword: Equatable, Sendable {
    public var password: String
    public var date: Date

    public init(password: String, date: Date) {
        self.password = password
        self.date = date
    }
}

/// The generator's password history of one vault, newest first. The passwords are encrypted with
/// the vault's user key. The history is not part of backups.
nonisolated extension VaultStorage {
    public static let generatorHistoryLimit = 100

    private struct StoredPassword: Codable {
        var password: String
        var date: Date
    }

    private func generatorHistoryURL(userId: String) -> URL {
        directory(userId: userId).appendingPathComponent("generator_history.json")
    }

    private func storedHistory(userId: String) -> [StoredPassword] {
        guard let data = try? Data(contentsOf: generatorHistoryURL(userId: userId)) else { return [] }
        return (try? JSONDecoder().decode([StoredPassword].self, from: data)) ?? []
    }

    public func generatorHistory(userId: String, userKey: SymmetricKey64) -> [GeneratedPassword] {
        storedHistory(userId: userId).compactMap { entry in
            (try? EncString(entry.password).decryptString(key: userKey))
                .map { GeneratedPassword(password: $0, date: entry.date) }
        }
    }

    public func addToGeneratorHistory(_ password: String, userId: String, userKey: SymmetricKey64, now: Date = Date()) throws {
        var entries = storedHistory(userId: userId)
        if let newest = entries.first,
           (try? EncString(newest.password).decryptString(key: userKey)) == password { return }
        entries.insert(StoredPassword(password: try EncString.encrypt(password, key: userKey).description, date: now), at: 0)
        let data = try JSONEncoder().encode(Array(entries.prefix(Self.generatorHistoryLimit)))
        try data.write(to: generatorHistoryURL(userId: userId), options: [.atomic, .completeFileProtection])
    }

    public func clearGeneratorHistory(userId: String) throws {
        let url = generatorHistoryURL(userId: userId)
        guard FileManager.default.fileExists(atPath: url.path) else { return }
        try FileManager.default.removeItem(at: url)
    }
}
