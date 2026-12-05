import Foundation

/// The offline half of the Have I Been Pwned password range lookup, the same as on Android.
///
/// Only the first 5 characters of the password's SHA-1 hash are ever sent; the service answers with
/// every known hash ending for that prefix and the comparison happens on the device.
nonisolated public enum PasswordBreach {
    /// The SHA-1 hash of `password` in upper case hex, split into the part that is sent and the
    /// part that stays on the device.
    public static func hashParts(of password: String) -> (prefix: String, suffix: String) {
        let hash = Crypto.sha1(Data(password.utf8)).map { String(format: "%02X", $0) }.joined()
        return (String(hash.prefix(5)), String(hash.dropFirst(5)))
    }

    /// How often the hash ending `suffix` appears in a range response (lines of `SUFFIX:COUNT`).
    /// Returns nil when the response is not a range list, so a bad answer never counts as "safe".
    public static func count(ofSuffix suffix: String, inRangeResponse response: String) -> Int? {
        var entries = 0
        var found = 0
        for line in response.split(whereSeparator: \.isNewline) {
            let parts = line.split(separator: ":", omittingEmptySubsequences: false)
            guard parts.count == 2, parts[0].count == 35, parts[0].allSatisfy(\.isHexDigit),
                  let count = Int(parts[1].trimmingCharacters(in: .whitespaces)) else { return nil }
            entries += 1
            if parts[0].caseInsensitiveCompare(suffix) == .orderedSame { found = count }
        }
        return entries > 0 ? found : nil
    }
}
