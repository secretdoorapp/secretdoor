# Privacy

SecretDoor keeps your vault on your phone and nowhere else. This page lists exactly what is
stored, what can leave the device and what permissions the app asks for.

## What is stored on your phone

- **Your vault**: logins, cards, identities, notes, SSH keys, passkeys, folders and attachments.
  Everything is encrypted on your device with a key that only your master password can unlock (see
  [Security](help/security.md)). Your items are never stored in readable form.
- **Settings**: your preferences (theme, timeout, autofill options and so on).
- **Unlock helpers you choose to turn on**: on Android, a PIN or biometric unlock keeps an
  encrypted copy of the vault key protected by the Android keystore. On iPhone, Face ID, Touch ID
  or PIN unlock keeps an encrypted or protected copy of the vault key in the iOS Keychain, on this
  device only.
- **Backups you create**: encrypted files saved wherever you choose. On iPhone, automatic backups
  also keep the backup file key in the iOS Keychain, on this device only.
- **On iPhone, a few details that are not encrypted**: the vault name, the master password hint if
  you set one, and the date of the last backup.

## What can leave your phone

SecretDoor has no account, no server, no sync, no analytics and no crash reporting.

### Known-breach check (Android and iPhone, optional)

SecretDoor can check whether a password appears in known data breaches. It does so only when you
ask: by tapping "Check password for data breaches" on a login, or when creating a vault, where
Android has a "Check known data breaches for this password" switch (off by default) and iPhone has
a "Check password for data breaches" button. The app sends the first 5
characters of the SHA-1 hash of the password to
[Have I Been Pwned](https://haveibeenpwned.com/API/v3#PwnedPasswords). The service answers with
a list of hash endings, and the comparison happens on your phone. Your password is never sent.

On iPhone, this check is available from version 1.0.3, and it is the app's only network request.

### Passkeys

On iPhone, from version 1.1.0, websites and apps can save a passkey in SecretDoor and sign in with
it through AutoFill. Passkeys are stored encrypted in your vault, and SecretDoor on iPhone makes no
network request for them.

On Android, when an app (not a browser) asks you to create or use a passkey, SecretDoor asks Google's
[Digital Asset Links](https://developers.google.com/digital-asset-links) service whether the app
belongs to the website. Only the website, the app's package name and its signing certificate
fingerprint are sent. No vault data is included. The Android app refuses every network connection
except this one and the breach check.

### Other things to know

Website icons are never downloaded, because each icon request would tell a server which sites you
have logins for.

If you choose to save backups to a cloud folder (for example Google Drive), that cloud service
receives the encrypted backup file, as you would expect. The file is encrypted before it leaves the
app.

## Permissions

### Android

| Permission | Why |
| --- | --- |
| Internet | Only for the breach check and the passkey check above. |
| Network state | Used to avoid network requests when there is no connection. |
| Camera | Scan a QR code that contains an authenticator key. Used only while the scanner is open. |
| Biometrics | Unlock with fingerprint or face if you turn it on. |
| Local network | Declared by the upstream app for self-hosted servers. SecretDoor does not use it. |

SecretDoor can also act as an Android **autofill service** and a **credential provider** (passkeys
and passwords through Android Credential Manager). Each of these is switched on by you in Android's
settings, and you can switch it off there at any time. SecretDoor does not use an accessibility
service and never reads what is on your screen.

### iPhone

| Permission | Why |
| --- | --- |
| Face ID | Unlock with Face ID if you turn it on. |

SecretDoor can also act as an iOS **AutoFill** provider. You switch it on in the iPhone's Settings,
and you can switch it off there at any time. If you turn on "Suggest logins above the keyboard" in
SecretDoor, iOS receives the usernames and websites of the unlocked vault, never passwords. From
version 1.1.0 this includes, for each passkey, its website, user name and the identifiers iOS needs
to offer it, never its private key.

## Your data and the law

SecretDoor does not collect personal data, so there is nothing to request, correct or delete on a
server. To remove your data, delete the vault in the app (Settings > Vault > Manage vaults) or
uninstall the app. On iPhone, delete the vault in the app before uninstalling, so that its keys
are also removed from the Keychain. Backup files you saved elsewhere stay where you saved them until you delete them.

## Contact

Questions about privacy can be sent to <contact@secretdoor.fyi> or raised as an issue in the
[project repository](https://github.com/secretdoorapp/secretdoor/issues).
