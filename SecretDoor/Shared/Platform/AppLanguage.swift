import Foundation

/// The languages of the app, the same list as in SecretDoor for Android. The texts are in
/// `Shared/Localizable.xcstrings`.
///
/// The choice is stored the way iOS stores a per-app language, so it also matches what the
/// iPhone Settings app shows. It takes effect the next time the app starts.
nonisolated enum AppLanguage {
    static let all: [(code: String, name: String)] = [
        ("af", "Afrikaans"), ("be", "Беларуская"), ("bg", "български"), ("ca", "català"),
        ("cs", "čeština"), ("da", "Dansk"), ("de", "Deutsch"), ("el", "Ελληνικά"),
        ("en", "English"), ("en-GB", "English (United Kingdom)"), ("es", "Español"), ("et", "eesti"),
        ("eu", "Euskara"), ("fa", "فارسی"), ("fi", "suomi"), ("fr", "Français"),
        ("hi", "हिन्दी"), ("hr", "hrvatski"), ("hu", "magyar"), ("id", "Bahasa Indonesia"),
        ("it", "Italiano"), ("he", "עברית"), ("ja", "日本語"), ("ko", "한국어"),
        ("lv", "Latvietis"), ("ml", "മലയാളം"), ("nb", "norsk (bokmål)"), ("nl", "Nederlands"),
        ("pl", "Polski"), ("pt-BR", "Português do Brasil"), ("pt-PT", "Português"), ("ro", "română"),
        ("ru", "русский"), ("sk", "slovenčina"), ("sr-Latn", "srpski (latinica)"), ("sv", "svenska"),
        ("th", "ไทย"), ("tr", "Türkçe"), ("uk", "українська"), ("vi", "Tiếng Việt"),
        ("zh-Hans", "中文（中国大陆）"), ("zh-Hant", "中文（台灣）"),
    ]

    private static let systemKey = "AppleLanguages"
    private static let sharedKey = "appearance.language"

    /// The chosen language; empty to follow the iPhone.
    static var selected: String {
        guard let domain = Bundle.main.bundleIdentifier,
              let stored = (UserDefaults.standard.persistentDomain(forName: domain)?[systemKey] as? [String])?.first
        else { return "" }
        return code(matching: stored) ?? ""
    }

    /// The listed language for an identifier such as `de-DE` or `zh-Hans-CN`.
    static func code(matching identifier: String) -> String? {
        var parts = identifier.split(separator: "-")
        while !parts.isEmpty {
            let candidate = parts.joined(separator: "-")
            if all.contains(where: { $0.code == candidate }) { return candidate }
            parts.removeLast()
        }
        return nil
    }

    static func select(_ code: String) {
        apply(code)
        SharedContainer.defaults.set(code, forKey: sharedKey)
    }

    /// Tells the AutoFill extension which language the app uses.
    static func publish() {
        SharedContainer.defaults.set(selected, forKey: sharedKey)
    }

    /// Used by the AutoFill extension to follow the app.
    static func followApp() {
        apply(SharedContainer.defaults.string(forKey: sharedKey) ?? "")
    }

    private static func apply(_ code: String) {
        if code.isEmpty {
            UserDefaults.standard.removeObject(forKey: systemKey)
        } else {
            UserDefaults.standard.set([code], forKey: systemKey)
        }
    }
}
