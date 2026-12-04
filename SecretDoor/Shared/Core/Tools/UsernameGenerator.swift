import Foundation

/// Username types offered by the generator, as in SecretDoor for Android.
nonisolated public enum UsernameType: String, Codable, CaseIterable, Identifiable, Sendable {
    case plusAddressedEmail, catchAllEmail, randomWord

    public var id: String { rawValue }

    public var title: String {
        switch self {
        case .plusAddressedEmail: return String(localized: "Plus addressed email")
        case .catchAllEmail: return String(localized: "Catch-all email")
        case .randomWord: return String(localized: "Random word")
        }
    }
}

nonisolated public struct UsernameOptions: Codable, Equatable, Sendable {
    public var type = UsernameType.plusAddressedEmail
    public var email = ""
    public var domain = ""
    public var capitalize = false
    public var includeNumber = false

    public init() {}
}

nonisolated public enum UsernameGenerator {
    private static let tagCharacters = Array("abcdefghijklmnopqrstuvwxyz0123456789")

    private static func randomTag() -> String {
        String((0..<8).map { _ in tagCharacters[Crypto.randomInt(below: tagCharacters.count)] })
    }

    /// The new username, or an empty string while the email address or domain is missing.
    public static func username(_ options: UsernameOptions) -> String {
        switch options.type {
        case .plusAddressedEmail:
            let email = options.email.trimmingCharacters(in: .whitespacesAndNewlines)
            guard let at = email.lastIndex(of: "@"), at != email.startIndex, email.index(after: at) != email.endIndex
            else { return "" }
            return "\(email[..<at])+\(randomTag())\(email[at...])"
        case .catchAllEmail:
            let domain = options.domain.trimmingCharacters(in: .whitespacesAndNewlines)
            guard !domain.isEmpty, !domain.contains("@") else { return "" }
            return "\(randomTag())@\(domain)"
        case .randomWord:
            var word = effLongWordlist[Crypto.randomInt(below: effLongWordlist.count)]
            if options.capitalize { word = word.prefix(1).uppercased() + word.dropFirst() }
            if options.includeNumber {
                let number = String(Crypto.randomInt(below: 10_000))
                word += String(repeating: "0", count: 4 - number.count) + number
            }
            return word
        }
    }
}
