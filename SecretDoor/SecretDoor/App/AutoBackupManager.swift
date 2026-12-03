import Foundation
import Observation
import UIKit

/// Automatic backups: the user picks a folder once (for example in iCloud Drive) and SecretDoor
/// rewrites `<vault name>.secretdoor` there daily or weekly. Backups are encrypted with the key
/// stored in the Keychain, so they also run while the vault is locked. iOS gives apps no exact
/// schedule, so a due backup is written the next time the app goes to the background or the
/// vault changes.
@Observable
final class AutoBackupManager {
    enum Frequency: String, CaseIterable, Identifiable, Codable {
        case off, daily, weekly
        var id: String { rawValue }

        var title: String {
            switch self {
            case .off: return String(localized: "Off")
            case .daily: return String(localized: "Daily")
            case .weekly: return String(localized: "Weekly")
            }
        }

        var interval: TimeInterval? {
            switch self {
            case .off: return nil
            case .daily: return 24 * 3600
            case .weekly: return 7 * 24 * 3600
            }
        }
    }

    struct Settings: Codable, Equatable {
        var frequency: Frequency = .off
        var folderBookmark: Data?
        var folderName: String?
        /// A backup file chosen in the save dialog (works with Google Drive); used instead of the folder.
        var fileBookmark: Data?
        var fileName: String?
        var lastSuccess: Date?
        var lastError: String?
        var lastAttempt: Date?
    }

    private(set) var settingsByVault: [String: Settings] = [:]
    private(set) var runningVaults: Set<String> = []

    init() {
        if let data = UserDefaults.standard.data(forKey: "autoBackupSettings"),
           let decoded = try? JSONDecoder().decode([String: Settings].self, from: data) {
            settingsByVault = decoded
        }
    }

    func settings(userId: String) -> Settings { settingsByVault[userId] ?? Settings() }

    func setFrequency(_ frequency: Frequency, userId: String) {
        update(userId: userId) { $0.frequency = frequency }
    }

    /// Remembers the folder picked in the document picker (a security-scoped URL).
    func setFolder(_ url: URL, userId: String) throws {
        let accessing = url.startAccessingSecurityScopedResource()
        defer { if accessing { url.stopAccessingSecurityScopedResource() } }
        let bookmark = try url.bookmarkData(options: [], includingResourceValuesForKeys: nil, relativeTo: nil)
        update(userId: userId) {
            $0.folderBookmark = bookmark
            $0.folderName = url.lastPathComponent
            $0.lastError = nil
            if $0.frequency == .off { $0.frequency = .daily }
        }
    }

    /// Remembers a backup file (the result of the save dialog) that later backups overwrite.
    func setFile(_ url: URL, userId: String) throws {
        let accessing = url.startAccessingSecurityScopedResource()
        defer { if accessing { url.stopAccessingSecurityScopedResource() } }
        let bookmark = try url.bookmarkData(options: [], includingResourceValuesForKeys: nil, relativeTo: nil)
        update(userId: userId) {
            $0.fileBookmark = bookmark
            $0.fileName = url.lastPathComponent
            $0.lastError = nil
            $0.lastSuccess = Date()
            if $0.frequency == .off { $0.frequency = .daily }
        }
    }

    func removeFile(userId: String) {
        update(userId: userId) {
            $0.fileBookmark = nil
            $0.fileName = nil
        }
    }

    /// Whether automatic backups have somewhere to go.
    func hasTarget(userId: String) -> Bool {
        let value = settings(userId: userId)
        return value.fileBookmark != nil || value.folderBookmark != nil
    }

    func removeSettings(userId: String) {
        settingsByVault[userId] = nil
        persist()
    }

    /// Writes a backup when one is due (or `force`).
    func runIfDue(storage: VaultStorage, meta: VaultMeta, afterChange: Bool = false, force: Bool = false) {
        let current = settings(userId: meta.userId)
        guard let bookmark = current.fileBookmark ?? current.folderBookmark, !runningVaults.contains(meta.userId) else { return }
        let targetsFile = current.fileBookmark != nil
        if !force {
            guard let interval = current.frequency.interval else { return }
            if let last = current.lastSuccess, Date().timeIntervalSince(last) < interval { return }
            // After a failure, wait a while instead of retrying on every change.
            if let attempt = current.lastAttempt, current.lastError != nil, Date().timeIntervalSince(attempt) < 3600, !afterChange {
                return
            }
        }
        guard let key = Keychain.readBackupKey(userId: meta.userId) else {
            update(userId: meta.userId) {
                $0.lastError = String(localized: "Unlock the vault once so automatic backups can be made.")
            }
            return
        }
        runningVaults.insert(meta.userId)
        // Ask iOS for time to finish when this runs as the app goes to the background.
        let backgroundTask = UIApplication.shared.beginBackgroundTask(withName: "SecretDoor backup")
        let fileName = "\(meta.displayName.replacingOccurrences(of: "/", with: "-")).\(BackupFile.fileExtension)"
        Task.detached(priority: .utility) { [weak self] in
            var refreshedBookmark: Data?
            let result: Result<Void, Error> = Result {
                var isStale = false
                let location = try URL(resolvingBookmarkData: bookmark, options: [], relativeTo: nil, bookmarkDataIsStale: &isStale)
                let accessing = location.startAccessingSecurityScopedResource()
                defer { if accessing { location.stopAccessingSecurityScopedResource() } }
                // Cloud providers such as Google Drive let bookmarks go stale; make a fresh one.
                if isStale { refreshedBookmark = try? location.bookmarkData(options: [], includingResourceValuesForKeys: nil, relativeTo: nil) }
                let data = try storage.makeBackup(userId: meta.userId, fileKey: key)
                if targetsFile {
                    try Self.overwrite(location, with: data)
                } else {
                    try Self.write(data, named: fileName, in: location)
                }
            }
            await MainActor.run {
                guard let self else {
                    UIApplication.shared.endBackgroundTask(backgroundTask)
                    return
                }
                defer { UIApplication.shared.endBackgroundTask(backgroundTask) }
                self.runningVaults.remove(meta.userId)
                self.update(userId: meta.userId) {
                    if let refreshedBookmark {
                        if targetsFile { $0.fileBookmark = refreshedBookmark } else { $0.folderBookmark = refreshedBookmark }
                    }
                    $0.lastAttempt = Date()
                    switch result {
                    case .success:
                        $0.lastSuccess = Date()
                        $0.lastError = nil
                    case let .failure(error):
                        $0.lastError = Self.describe(error)
                    }
                }
            }
        }
    }

    /// Writes the backup the way cloud folders (Google Drive, iCloud Drive, Dropbox) expect:
    /// the file is prepared in a temporary folder and then copied or swapped in through a file
    /// coordinator. Writing atomically straight into the cloud folder, as before, can fail with
    /// providers that do not allow the temporary file it creates there.
    private static func write(_ data: Data, named fileName: String, in folder: URL) throws {
        let fileManager = FileManager.default
        let temporary = fileManager.temporaryDirectory.appendingPathComponent("backup-\(UUID().uuidString)", isDirectory: true)
        try fileManager.createDirectory(at: temporary, withIntermediateDirectories: true)
        defer { try? fileManager.removeItem(at: temporary) }
        let source = temporary.appendingPathComponent(fileName)
        try data.write(to: source, options: .completeFileProtection)

        let target = folder.appendingPathComponent(fileName)
        var coordinationError: NSError?
        var writeError: Error?
        NSFileCoordinator().coordinate(writingItemAt: target, options: .forReplacing, error: &coordinationError) { url in
            do {
                if fileManager.fileExists(atPath: url.path) {
                    _ = try fileManager.replaceItemAt(url, withItemAt: source)
                } else {
                    try fileManager.copyItem(at: source, to: url)
                }
            } catch {
                writeError = error
            }
        }
        if let error = coordinationError ?? writeError { throw error }
    }

    /// Replaces the contents of the chosen backup file in place.
    private static func overwrite(_ file: URL, with data: Data) throws {
        let fileManager = FileManager.default
        let temporary = fileManager.temporaryDirectory.appendingPathComponent("backup-\(UUID().uuidString)", isDirectory: true)
        try fileManager.createDirectory(at: temporary, withIntermediateDirectories: true)
        defer { try? fileManager.removeItem(at: temporary) }
        let source = temporary.appendingPathComponent(file.lastPathComponent)
        try data.write(to: source, options: .completeFileProtection)
        var coordinationError: NSError?
        var writeError: Error?
        NSFileCoordinator().coordinate(writingItemAt: file, options: .forReplacing, error: &coordinationError) { url in
            do {
                _ = try fileManager.replaceItemAt(url, withItemAt: source)
            } catch {
                // Some providers refuse the swap; rewrite the contents instead.
                do { try data.write(to: url) } catch { writeError = error }
            }
        }
        if let error = coordinationError ?? writeError { throw error }
    }

    /// A readable message that also names the system error, so a failure can be reported exactly.
    private static func describe(_ error: Error) -> String {
        let nsError = error as NSError
        var text = nsError.localizedDescription
        if let reason = nsError.localizedFailureReason, !text.contains(reason) { text += " " + reason }
        let underlying = (nsError.userInfo[NSUnderlyingErrorKey] as? NSError).map { " / \($0.domain) \($0.code)" } ?? ""
        return "\(text) (\(nsError.domain) \(nsError.code)\(underlying))"
    }

    private func update(userId: String, _ change: (inout Settings) -> Void) {
        var value = settings(userId: userId)
        change(&value)
        settingsByVault[userId] = value
        persist()
    }

    private func persist() {
        if let data = try? JSONEncoder().encode(settingsByVault) {
            UserDefaults.standard.set(data, forKey: "autoBackupSettings")
        }
    }
}
