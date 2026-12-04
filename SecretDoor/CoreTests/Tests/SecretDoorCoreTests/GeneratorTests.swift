import XCTest
@testable import SecretDoorCore

final class GeneratorTests: XCTestCase {
    func testUsernames() {
        var options = UsernameOptions()
        XCTAssertEqual(UsernameGenerator.username(options), "")
        options.email = "me@example.com"
        XCTAssertNotNil(UsernameGenerator.username(options).range(of: "^me\\+[a-z0-9]{8}@example\\.com$", options: .regularExpression))
        options.type = .catchAllEmail
        XCTAssertEqual(UsernameGenerator.username(options), "")
        options.domain = "example.org"
        XCTAssertNotNil(UsernameGenerator.username(options).range(of: "^[a-z0-9]{8}@example\\.org$", options: .regularExpression))
        options.type = .randomWord
        options.capitalize = true
        options.includeNumber = true
        XCTAssertNotNil(UsernameGenerator.username(options).range(of: "^[A-Z][a-z-]*[0-9]{4}$", options: .regularExpression))
    }

    func testGeneratorHistoryIsEncryptedAndNewestFirst() throws {
        let storage = VaultStorage(root: FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString))
        defer { try? FileManager.default.removeItem(at: storage.root) }
        let vault = try storage.createVault(masterPassword: "correct horse battery", hint: nil, name: nil)
        let id = vault.meta.userId
        try storage.addToGeneratorHistory("first-secret", userId: id, userKey: vault.userKey)
        try storage.addToGeneratorHistory("second-secret", userId: id, userKey: vault.userKey)
        try storage.addToGeneratorHistory("second-secret", userId: id, userKey: vault.userKey)
        XCTAssertEqual(storage.generatorHistory(userId: id, userKey: vault.userKey).map(\.password), ["second-secret", "first-secret"])
        let raw = try String(contentsOf: storage.directory(userId: id).appendingPathComponent("generator_history.json"), encoding: .utf8)
        XCTAssertFalse(raw.contains("secret"))
        try storage.clearGeneratorHistory(userId: id)
        XCTAssertTrue(storage.generatorHistory(userId: id, userKey: vault.userKey).isEmpty)
    }

    func testDefaultMatchAndBlockedWebsites() {
        XCTAssertTrue(UriMatcher.matches(uri: "example.com", match: nil, target: "https://login.example.com"))
        XCTAssertFalse(UriMatcher.matches(uri: "example.com", match: nil, target: "https://login.example.com", defaultMatch: .host))
        XCTAssertTrue(UriMatcher.matches(uri: "example.com", match: .domain, target: "https://login.example.com", defaultMatch: .never))
        XCTAssertTrue(UriMatcher.isBlocked("https://example.com/login", by: ["example.com"]))
        XCTAssertFalse(UriMatcher.isBlocked("https://other.com", by: ["example.com"]))
    }
}
