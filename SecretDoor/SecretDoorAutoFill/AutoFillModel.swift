import AuthenticationServices
import Foundation
import Observation

/// State of the AutoFill sheet: unlock a vault, then pick (or directly fill) a login.
@Observable
final class AutoFillModel {
    enum Phase: Equatable { case noVault, locked, unlocked }

    let storage = SharedContainer.vaultStorage()
    private(set) var phase: Phase = .noVault
    private(set) var vaults: [VaultMeta] = []
    private(set) var meta: VaultMeta?
    private(set) var logins: [CipherView] = []
    private(set) var targets: [String] = []
    private(set) var isBiometricUnlockAvailable = false
    /// A login waiting for the master password (re-prompt) before it is used.
    var pendingReprompt: CipherView?
    var errorMessage: String?
    @ObservationIgnored private var afterReprompt: () -> Void = {}

    @ObservationIgnored private var userKey: SymmetricKey64?
    @ObservationIgnored private var unlockedWithMasterPassword = false
    /// The login chosen in the QuickType bar, filled right after unlocking.
    @ObservationIgnored private var requestedCipherId: String?

    /// A password iOS saw being entered, to be saved to the vault (nil when filling).
    struct SaveRequest: Equatable {
        var serviceIdentifier: String
        var username: String
        var password: String
        var title: String?
    }

    private(set) var saveRequest: SaveRequest?
    var isSaving: Bool { saveRequest != nil }

    /// A website asking to sign in with a passkey.
    struct PasskeyRequest {
        var rpId: String
        var clientDataHash: Data
        /// The passkeys the website accepts; empty for any of its passkeys.
        var allowed: [Data]
        /// The one chosen above the keyboard, used right after unlocking.
        var chosen: Data?
    }

    /// A website asking to create a passkey.
    struct RegistrationRequest {
        var rpId: String
        var userName: String
        var userHandle: Data
        var clientDataHash: Data
        /// Passkeys the website already knows: if the vault has one, no other is made.
        var excluded: [Data]
    }

    private(set) var passkeyRequest: PasskeyRequest?
    private(set) var registration: RegistrationRequest?

    /// The saved login for the same website and user name, if there is one.
    var existingLogin: CipherView? {
        guard let request = saveRequest else { return nil }
        return logins.first {
            UriMatcher.matches($0.login, target: request.serviceIdentifier)
                && $0.login.username.caseInsensitiveCompare(request.username) == .orderedSame
        }
    }

    @ObservationIgnored var completeSave: () -> Void = {}
    @ObservationIgnored var complete: (ASPasswordCredential) -> Void = { _ in }
    @ObservationIgnored var completePasskey: (ASPasskeyAssertionCredential) -> Void = { _ in }
    @ObservationIgnored var completeRegistration: (ASPasskeyRegistrationCredential) -> Void = { _ in }
    @ObservationIgnored var cancel: () -> Void = {}
    @ObservationIgnored var alreadyRegistered: () -> Void = {}

    /// The domain shown in the title ("Logins for example.com").
    var targetHost: String? { registration?.rpId ?? passkeyRequest?.rpId ?? targets.lazy.compactMap(UriMatcher.host(of:)).first }

    // MARK: Starting

    func start(serviceIdentifiers: [ASCredentialServiceIdentifier], recordIdentifier: String?) {
        targets = serviceIdentifiers.map(\.identifier)
        vaults = storage.vaults()
        let requested = AutoFillIdentities.parse(recordIdentifier: recordIdentifier)
        requestedCipherId = requested?.cipherId
        let activeId = requested?.userId ?? storage.registry().activeUserId
        selectVault(vaults.first { $0.userId == activeId } ?? vaults.first)
    }

    func startSaving(serviceIdentifier: ASCredentialServiceIdentifier, username: String, password: String, title: String?) {
        saveRequest = SaveRequest(serviceIdentifier: serviceIdentifier.identifier, username: username, password: password, title: title)
        start(serviceIdentifiers: [serviceIdentifier], recordIdentifier: nil)
    }

    func startPasskey(_ request: PasskeyRequest, serviceIdentifiers: [ASCredentialServiceIdentifier], recordIdentifier: String?) {
        passkeyRequest = request
        start(serviceIdentifiers: serviceIdentifiers, recordIdentifier: recordIdentifier)
    }

    func startRegistration(_ request: RegistrationRequest) {
        registration = request
        start(serviceIdentifiers: [], recordIdentifier: nil)
    }

    func selectVault(_ meta: VaultMeta?) {
        self.meta = meta
        userKey = nil
        logins = []
        phase = meta == nil ? .noVault : .locked
        isBiometricUnlockAvailable = meta.map { Keychain.hasBiometricKey(userId: $0.userId) } ?? false
    }

    // MARK: Unlocking

    func unlock(masterPassword: String) async throws {
        guard let meta else { throw VaultError.noVault }
        let storage = storage
        let key = try await Task.detached(priority: .userInitiated) {
            try storage.unlock(userId: meta.userId, masterPassword: masterPassword)
        }.value
        unlockedWithMasterPassword = true
        try open(userKey: key)
    }

    func unlockWithBiometrics() async throws {
        guard let meta else { throw VaultError.noVault }
        let reason = isSaving
            ? String(localized: "Unlock \(meta.displayName) to save a password")
            : registration != nil || passkeyRequest != nil
                ? String(localized: "Unlock \(meta.displayName) to use a passkey")
                : String(localized: "Unlock \(meta.displayName) to fill a password")
        let key = try await Task.detached(priority: .userInitiated) {
            try Keychain.readBiometricKey(userId: meta.userId, reason: reason)
        }.value
        unlockedWithMasterPassword = false
        try open(userKey: key)
    }

    private func open(userKey: SymmetricKey64) throws {
        guard let meta else { return }
        let records = try storage.records(userId: meta.userId)
        self.userKey = userKey
        logins = records.ciphers
            .compactMap { CipherCrypto.decrypt($0, userKey: userKey) }
            .filter { $0.type == .login && !$0.isDeleted && $0.archivedDate == nil && !$0.hasDecryptionErrors }
            .sorted { $0.name.localizedCaseInsensitiveCompare($1.name) == .orderedAscending }
        phase = .unlocked
        if let registration {
            if logins.contains(where: { login in
                login.login.passkeys.contains { $0.rpId == registration.rpId && $0.credentialIdData.map(registration.excluded.contains) == true }
            }) {
                alreadyRegistered()
            }
        } else if let chosen = passkeyRequest?.chosen {
            if let match = passkeyChoices.first(where: { $0.passkey.credentialIdData == chosen }) {
                requestedCipherId = nil
                select(match)
            }
        } else if passkeyRequest == nil, let id = requestedCipherId, let login = logins.first(where: { $0.id == id }) {
            requestedCipherId = nil
            select(login)
        }
    }

    // MARK: Passkeys

    struct PasskeyChoice: Identifiable {
        let login: CipherView
        let passkey: PasskeyView
        var id: String { "\(login.id)|\(passkey.credentialId)" }
    }

    /// The saved passkeys the asking website accepts.
    var passkeyChoices: [PasskeyChoice] {
        guard let request = passkeyRequest else { return [] }
        return logins.flatMap { login in
            login.login.passkeys
                .filter { passkey in
                    passkey.rpId == request.rpId
                        && (request.allowed.isEmpty || passkey.credentialIdData.map(request.allowed.contains) == true)
                }
                .map { PasskeyChoice(login: login, passkey: $0) }
        }
    }

    func select(_ choice: PasskeyChoice) {
        verifyingReprompt(choice.login) { [weak self] in self?.sign(choice) }
    }

    private func sign(_ choice: PasskeyChoice) {
        guard let request = passkeyRequest, let credentialId = choice.passkey.credentialIdData else { return }
        do {
            let assertion = try choice.passkey.sign(clientDataHash: request.clientDataHash)
            if let updated = assertion.updated {
                var view = choice.login
                view.login.passkeys = view.login.passkeys.map { $0.credentialId == updated.credentialId ? updated : $0 }
                try store(view, isNew: false)
            }
            completePasskey(ASPasskeyAssertionCredential(
                userHandle: choice.passkey.userHandleData ?? Data(),
                relyingParty: request.rpId,
                signature: assertion.signature,
                clientDataHash: request.clientDataHash,
                authenticatorData: assertion.authenticatorData,
                credentialID: credentialId
            ))
        } catch {
            errorMessage = String(localized: "This passkey could not be used.")
        }
    }

    /// Logins of the website, offered as a home for a new passkey.
    var registrationCandidates: [CipherView] {
        guard let registration else { return [] }
        return logins.filter { login in
            login.login.passkeys.contains { $0.rpId == registration.rpId }
                || UriMatcher.matches(login.login, target: "https://" + registration.rpId)
        }
    }

    /// Makes the passkey and saves it, in `existing` (replacing its passkey) or in a new login.
    func register(in existing: CipherView?) {
        if let existing {
            verifyingReprompt(existing) { [weak self] in self?.saveRegistration(in: existing) }
        } else {
            saveRegistration(in: nil)
        }
    }

    private func saveRegistration(in existing: CipherView?) {
        guard let request = registration else { return }
        let made = PasskeyView.register(rpId: request.rpId, userName: request.userName, userHandle: request.userHandle)
        var view = existing ?? CipherView(type: .login)
        if existing == nil {
            view.name = request.rpId
            view.login.username = request.userName
            view.login.uris = [LoginUriView(uri: "https://" + request.rpId)]
        }
        view.login.passkeys = [made.passkey]
        do {
            try store(view, isNew: existing == nil)
            completeRegistration(ASPasskeyRegistrationCredential(
                relyingParty: request.rpId,
                clientDataHash: request.clientDataHash,
                credentialID: made.credentialId,
                attestationObject: made.attestationObject
            ))
        } catch {
            errorMessage = (error as? LocalizedError)?.errorDescription ?? error.localizedDescription
        }
    }

    /// Writes a new or changed login to the vault and updates the suggestions above the keyboard.
    private func store(_ view: CipherView, isNew: Bool) throws {
        guard let meta, let userKey else { throw VaultError.noVault }
        var records = try storage.records(userId: meta.userId)
        if !isNew, let index = records.ciphers.firstIndex(where: { $0["id"]?.stringValue == view.id }) {
            records.ciphers[index] = try CipherCrypto.encrypt(view, original: records.ciphers[index], userKey: userKey)
        } else {
            records.ciphers.append(try CipherCrypto.encrypt(view, original: nil, userKey: userKey))
        }
        try storage.saveCiphers(records.ciphers, userId: meta.userId)
        AutoFillIdentities.update(userId: meta.userId, ciphers: records.ciphers.compactMap { CipherCrypto.decrypt($0, userKey: userKey) })
    }

    // MARK: Choosing a login

    /// Logins whose websites match the page or app.
    var suggestions: [CipherView] {
        let allowed = targets.filter { !UriMatcher.isBlocked($0, by: SharedContainer.blockedUris) }
        return logins.filter { login in
            allowed.contains { UriMatcher.matches(login.login, target: $0, defaultMatch: SharedContainer.defaultUriMatch) }
        }
    }

    func select(_ login: CipherView) {
        verifyingReprompt(login) { [weak self] in self?.fill(login) }
    }

    /// Runs `action`, asking for the master password first if the item is protected.
    private func verifyingReprompt(_ login: CipherView, then action: @escaping () -> Void) {
        if login.reprompt && !unlockedWithMasterPassword {
            afterReprompt = action
            pendingReprompt = login
        } else {
            action()
        }
    }

    /// Checks the master password for a re-prompt item and carries on.
    func confirmReprompt(masterPassword: String) async -> Bool {
        guard pendingReprompt != nil, let meta else { return false }
        let storage = storage
        let key = try? await Task.detached(priority: .userInitiated) {
            try storage.unlock(userId: meta.userId, masterPassword: masterPassword)
        }.value
        guard key != nil, key == userKey else { return false }
        pendingReprompt = nil
        afterReprompt()
        return true
    }

    // MARK: Saving

    /// Adds a new login for the website, or changes the password of `existing`.
    func save(name: String, username: String, password: String, replacing existing: CipherView?) throws {
        guard let meta, let userKey, let request = saveRequest else { throw VaultError.noVault }
        var records = try storage.records(userId: meta.userId)
        if let existing, let index = records.ciphers.firstIndex(where: { $0["id"]?.stringValue == existing.id }) {
            var view = existing
            if !view.login.password.isEmpty, view.login.password != password {
                view.passwordHistory.insert(PasswordHistoryView(password: view.login.password, lastUsedDate: Date()), at: 0)
                view.passwordHistory = Array(view.passwordHistory.prefix(5))
                view.login.passwordRevisionDate = Date()
            }
            view.login.username = username
            view.login.password = password
            records.ciphers[index] = try CipherCrypto.encrypt(view, original: records.ciphers[index], userKey: userKey)
        } else {
            var view = CipherView(type: .login)
            view.name = name
            view.login.username = username
            view.login.password = password
            if let host = UriMatcher.host(of: request.serviceIdentifier) {
                view.login.uris = [LoginUriView(uri: "https://" + host)]
            }
            records.ciphers.append(try CipherCrypto.encrypt(view, original: nil, userKey: userKey))
        }
        try storage.saveCiphers(records.ciphers, userId: meta.userId)
        // Offer the login above the keyboard as well.
        let all = records.ciphers.compactMap { CipherCrypto.decrypt($0, userKey: userKey) }
        AutoFillIdentities.update(userId: meta.userId, ciphers: all)
        completeSave()
    }

    private func fill(_ login: CipherView) {
        if SharedContainer.copiesTotpAfterFill, let totp = TotpConfig(login.login.totp) {
            AutoFillIdentities.copyToClipboard(totp.code())
        }
        complete(ASPasswordCredential(user: login.login.username, password: login.login.password))
    }
}
