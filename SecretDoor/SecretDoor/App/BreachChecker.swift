import Foundation

/// Asks Have I Been Pwned whether a password appears in known data breaches. This is the app's only
/// network request, and it is made only when the user asks for it (see `PasswordBreach`). The
/// AutoFill extension does not include it.
enum BreachChecker {
    struct Unavailable: LocalizedError {
        var errorDescription: String? {
            String(localized: "The password could not be checked. Make sure you are connected to the internet and try again.")
        }
    }

    /// How many times `password` has appeared in known data breaches.
    static func count(of password: String) async throws -> Int {
        let parts = PasswordBreach.hashParts(of: password)
        guard let url = URL(string: "https://api.pwnedpasswords.com/range/\(parts.prefix)") else { throw Unavailable() }
        var request = URLRequest(url: url, timeoutInterval: 15)
        // Pads every answer to a similar size, so its length does not hint at the prefix asked for.
        request.setValue("true", forHTTPHeaderField: "Add-Padding")
        // No cache, cookies or anything else is kept between checks.
        let session = URLSession(configuration: .ephemeral)
        defer { session.finishTasksAndInvalidate() }
        guard let (data, response) = try? await session.data(for: request),
              (response as? HTTPURLResponse)?.statusCode == 200,
              let count = PasswordBreach.count(ofSuffix: parts.suffix, inRangeResponse: String(decoding: data, as: UTF8.self))
        else { throw Unavailable() }
        return count
    }
}
