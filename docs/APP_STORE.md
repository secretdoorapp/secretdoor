# App Store listing (iPhone)

Text for App Store Connect. Character limits are in brackets.

## App name [30]
SecretDoor – Password Vault

## Subtitle [30]
Offline. No account. No server.

## Promotional text [170]
Your passwords stay on your iPhone, encrypted with a key only your master password can open. No account, no cloud, no tracking.

## Keywords [100]
password,manager,vault,offline,autofill,2FA,authenticator,TOTP,generator,private,secure,notes,Face ID

## Description [4000]
SecretDoor is a password manager that keeps your vault on your iPhone and nowhere else. There is no account, no server, no sync service and no tracking.

YOUR VAULT STAYS WITH YOU
• Everything is encrypted on your device with a key only your master password can unlock
• No account, no sign-up, no analytics, no crash reporting
• Unlock with your master password, a PIN, or Face ID / Touch ID
• Free and open source (GPLv3), so anyone can inspect the code

STORE MORE THAN PASSWORDS
• Logins, cards, identities, secure notes and SSH keys
• Bank accounts, driver's licenses and passports
• Built-in authenticator codes (TOTP) for two-step verification
• Folders, favorites, archive, search and file attachments, with previews of pictures and PDFs
• Several vaults on one phone, each with its own master password

FILL IT IN FOR YOU
• AutoFill in Safari and other apps
• Save passkeys and sign in with them
• Password, passphrase and username generator
• Optional check of whether a password has appeared in known data breaches

BACKUPS YOU CONTROL
• Save an encrypted backup file anywhere, such as iCloud Drive
• Schedule automatic daily or weekly backups to a file you choose
• Restore your vault on a new iPhone, or share backups with SecretDoor for Android
• Export your items as JSON or CSV

PRIVATE BY DESIGN
• Copied passwords never leave this iPhone (no Universal Clipboard) and are cleared after a time you choose
• The screen is hidden in the app switcher, and optionally while it is being recorded
• The app uses the network only when you ask it to check a password for data breaches

IN YOUR LANGUAGE
• The same choice of languages as SecretDoor for Android (some texts are still in English)

SecretDoor is based on the open source Bitwarden app and is not affiliated with or endorsed by Bitwarden Inc.

## What's new (1.1.0)
• Passkeys: save them and sign in to websites and apps
• Optional check of whether a password has appeared in known data breaches, on a login or for a new master password
• Save new passwords from websites into your vault (iOS 26.2 or later)
• Archive items you want to keep out of search and AutoFill
• Create folders from the vault screen or while editing an item
• Choose the app's language
• Username generator and generator history
• Default website match detection for AutoFill, and a list of websites to block
• Automatic backups now go to a backup file you choose. If you used a backup folder, choose a file in Settings > Vault > Backup
• Advice on strong master passwords, and clearer settings and wording

## URLs
- Support URL: https://secretdoor.fyi
- Marketing URL: https://secretdoor.fyi
- Privacy Policy URL: https://secretdoor.fyi/privacy/
- Contact email: contact@secretdoor.fyi

## Copyright
2026 <your name or company>

## Categories and ratings
- Primary category: Utilities (alternative: Productivity). Secondary: none.
- Age rating: all questionnaire answers "No" (expect 4+).
- Price: free. Availability: all countries.

## App Privacy
Data Not Collected. The app has no tracking and no analytics. Its only network request is the
optional breach check, which sends the first 5 characters of a SHA-1 hash of a password to Have I
Been Pwned. That cannot identify the password or the user.

## App Review Information
- Sign-in required: No.
- Notes: SecretDoor is an offline password manager. There is no account or server. To try it, tap
  "Create vault", choose any master password of 12 or more characters, and add a login with the
  "+" button. AutoFill is turned on in Settings > General > AutoFill & Passwords > SecretDoor.
  Face ID and PIN unlock are optional and are turned on in Settings > Account security. The app
  is free software (GPLv3) with an App Store distribution permission (see LICENSE).
  Changes since the approved 1.0.2: the app now makes one optional network request (the data
  breach check below); before, it used no network. New in 1.1.0: passkeys, through the AutoFill extension. With SecretDoor turned on under
  AutoFill & Passwords, create a passkey on a test site such as https://webauthn.io, choose
  SecretDoor, unlock and tap "Save passkey as new login"; then sign in on the same site. Also new:
  archive (item screen, "More" menu) and a language choice in Settings > Appearance.
  Optional data breach check: Open a login and tap "Check password for data
  breaches"; the same button is on the screen for creating a vault. Only
  the first 5 characters of the password's SHA-1 hash are sent to api.pwnedpasswords.com (Have I
  Been Pwned), and the comparison happens on the device. Nothing is sent unless the user asks.

## Export compliance
Uses only the encryption built into iOS, including HTTPS (`ITSAppUsesNonExemptEncryption` = NO).

## Screenshots
Required sizes: iPhone 6.9" (1320x2868) and iPad 13" (2064x2752). Files are in
`fastlane/metadata/ios/screenshots/` when generated.
