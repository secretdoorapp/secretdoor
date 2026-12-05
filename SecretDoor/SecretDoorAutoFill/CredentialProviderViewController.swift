import AuthenticationServices
import SwiftUI

/// Entry point of the AutoFill extension. iOS calls it when the user picks SecretDoor in a
/// password field (list of logins) or taps a SecretDoor login above the keyboard (one login).
final class CredentialProviderViewController: ASCredentialProviderViewController {
    private let model = AutoFillModel()

    override init(nibName nibNameOrNil: String?, bundle nibBundleOrNil: Bundle?) {
        AppLanguage.followApp()
        super.init(nibName: nibNameOrNil, bundle: nibBundleOrNil)
    }

    required init?(coder: NSCoder) {
        AppLanguage.followApp()
        super.init(coder: coder)
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        model.complete = { [weak self] credential in
            self?.extensionContext.completeRequest(withSelectedCredential: credential, completionHandler: nil)
        }
        model.completePasskey = { [weak self] credential in
            self?.extensionContext.completeAssertionRequest(using: credential, completionHandler: nil)
        }
        model.completeRegistration = { [weak self] credential in
            self?.extensionContext.completeRegistrationRequest(using: credential, completionHandler: nil)
        }
        model.alreadyRegistered = { [weak self] in
            if #available(iOS 18.0, *) {
                self?.extensionContext.cancelRequest(withError: Self.error(.matchedExcludedCredential))
            } else {
                self?.extensionContext.cancelRequest(withError: Self.error(.failed))
            }
        }
        model.cancel = { [weak self] in
            self?.extensionContext.cancelRequest(withError: Self.error(.userCanceled))
        }
        model.completeSave = { [weak self] in
            if #available(iOS 26.2, *) {
                self?.extensionContext.completeSavePasswordRequest(completionHandler: nil)
            }
        }
        let host = UIHostingController(rootView: AutoFillRootView().environment(model))
        addChild(host)
        host.view.frame = view.bounds
        host.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(host.view)
        host.didMove(toParent: self)
    }

    /// The user chose SecretDoor for a password field: show matching logins.
    override func prepareCredentialList(for serviceIdentifiers: [ASCredentialServiceIdentifier]) {
        model.start(serviceIdentifiers: serviceIdentifiers, recordIdentifier: nil)
    }

    /// A website offers a passkey sign-in and the user chose SecretDoor: show its passkeys, and
    /// the matching passwords.
    override func prepareCredentialList(
        for serviceIdentifiers: [ASCredentialServiceIdentifier],
        requestParameters: ASPasskeyCredentialRequestParameters
    ) {
        model.startPasskey(
            .init(
                rpId: requestParameters.relyingPartyIdentifier,
                clientDataHash: requestParameters.clientDataHash,
                allowed: requestParameters.allowedCredentials
            ),
            serviceIdentifiers: serviceIdentifiers,
            recordIdentifier: nil
        )
    }

    /// A website wants to create a passkey in SecretDoor.
    override func prepareInterface(forPasskeyRegistration registrationRequest: any ASCredentialRequest) {
        guard let request = registrationRequest as? ASPasskeyCredentialRequest,
              let identity = request.credentialIdentity as? ASPasskeyCredentialIdentity,
              request.supportedAlgorithms.contains(.ES256) else {
            extensionContext.cancelRequest(withError: Self.error(.failed))
            return
        }
        var excluded = [Data]()
        if #available(iOS 18.0, *) {
            excluded = request.excludedCredentials?.map(\.credentialID) ?? []
        }
        model.startRegistration(.init(
            rpId: identity.relyingPartyIdentifier,
            userName: identity.userName,
            userHandle: identity.userHandle,
            clientDataHash: request.clientDataHash,
            excluded: excluded
        ))
    }

    /// iOS asks for a login without showing anything. The vault key is never stored unprotected,
    /// so the vault has to be unlocked first.
    override func provideCredentialWithoutUserInteraction(for credentialRequest: any ASCredentialRequest) {
        extensionContext.cancelRequest(withError: Self.error(.userInteractionRequired))
    }

    /// The user tapped a SecretDoor login above the keyboard: unlock, then fill it.
    override func prepareInterfaceToProvideCredential(for credentialRequest: any ASCredentialRequest) {
        if let request = credentialRequest as? ASPasskeyCredentialRequest,
           let passkey = request.credentialIdentity as? ASPasskeyCredentialIdentity {
            model.startPasskey(
                .init(
                    rpId: passkey.relyingPartyIdentifier,
                    clientDataHash: request.clientDataHash,
                    allowed: [],
                    chosen: passkey.credentialID
                ),
                serviceIdentifiers: [],
                recordIdentifier: passkey.recordIdentifier
            )
            return
        }
        let identity = credentialRequest.credentialIdentity as? ASPasswordCredentialIdentity
        model.start(
            serviceIdentifiers: identity.map { [$0.serviceIdentifier] } ?? [],
            recordIdentifier: identity?.recordIdentifier
        )
    }

    /// iOS offers a password it saw being entered. The vault is locked until the user unlocks it,
    /// so a save always needs the screen (below). Passwords that were only generated and filled
    /// into a form are not saved: nobody has submitted them yet.
    @available(iOS 26.2, *)
    override func performWithoutUserInteractionIfPossible(savePasswordRequest: ASSavePasswordRequest) {
        if savePasswordRequest.event == .generatedPasswordFilled {
            extensionContext.cancelRequest(withError: Self.error(.failed))
        } else {
            extensionContext.cancelRequest(withError: Self.error(.userInteractionRequired))
        }
    }

    /// Unlock the vault, then ask whether to save the login.
    @available(iOS 26.2, *)
    override func prepareInterface(for savePasswordRequest: ASSavePasswordRequest) {
        model.startSaving(
            serviceIdentifier: savePasswordRequest.serviceIdentifier,
            username: savePasswordRequest.credential.user,
            password: savePasswordRequest.credential.password,
            title: savePasswordRequest.title
        )
    }

    private static func error(_ code: ASExtensionError.Code) -> NSError {
        NSError(domain: ASExtensionErrorDomain, code: code.rawValue)
    }
}
