import SwiftUI

struct AutoFillRootView: View {
    @Environment(AutoFillModel.self) private var model

    var body: some View {
        NavigationStack {
            Group {
                switch model.phase {
                case .noVault:
                    ContentUnavailableView(
                        "No vault",
                        systemImage: "lock.slash",
                        description: Text("Open SecretDoor to create or restore a vault first.")
                    )
                case .locked:
                    AutoFillUnlockView()
                case .unlocked:
                    if model.registration != nil {
                        AutoFillRegistrationView()
                    } else if model.isSaving {
                        AutoFillSaveView()
                    } else {
                        AutoFillListView()
                    }
                }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { model.cancel() }
                }
            }
            .modifier(RepromptAlerts())
        }
    }
}

private struct AutoFillUnlockView: View {
    @Environment(AutoFillModel.self) private var model
    @State private var password = ""
    @State private var isRevealed = false
    @State private var isWorking = false
    @State private var error: String?
    @State private var didTryBiometrics = false
    @FocusState private var isFocused: Bool

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                Image("ArtMasterKey")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 72, height: 72)
                    .padding(.top, 24)
                    .accessibilityHidden(true)
                VStack(spacing: 4) {
                    Text(model.isSaving ? "Unlock to save a password"
                         : model.registration != nil ? "Unlock to save a passkey"
                         : model.passkeyRequest != nil ? "Unlock to use a passkey"
                         : "Unlock to fill a password").font(.title3.bold())
                    if let host = model.targetHost {
                        Text(host).foregroundStyle(.secondary)
                    }
                }
                if model.vaults.count > 1 {
                    Picker("Vault", selection: Binding(
                        get: { model.meta?.userId ?? "" },
                        set: { id in
                            model.selectVault(model.vaults.first { $0.userId == id })
                            password = ""
                            error = nil
                        }
                    )) {
                        ForEach(model.vaults, id: \.userId) { Text($0.displayName).tag($0.userId) }
                    }
                    .pickerStyle(.menu)
                }
                VStack(alignment: .leading, spacing: 6) {
                    HStack {
                        Group {
                            if isRevealed {
                                TextField("Master password", text: $password)
                            } else {
                                SecureField("Master password", text: $password)
                            }
                        }
                        .textContentType(.password)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .focused($isFocused)
                        .submitLabel(.go)
                        .onSubmit(unlock)
                        Button {
                            isRevealed.toggle()
                        } label: {
                            Image(systemName: isRevealed ? "eye.slash" : "eye").foregroundStyle(.secondary)
                        }
                        .buttonStyle(.borderless)
                    }
                    .padding(12)
                    .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 10))
                    if let error {
                        Text(error).font(.footnote).foregroundStyle(.red)
                    }
                }
                Button(action: unlock) {
                    HStack {
                        Text("Unlock")
                        if isWorking { ProgressView().padding(.leading, 4) }
                    }
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                .disabled(password.isEmpty || isWorking)
                if model.isBiometricUnlockAvailable {
                    Button(action: unlockWithBiometrics) {
                        Label("Unlock with \(Biometrics.available.title)", systemImage: Biometrics.available.systemImage)
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .controlSize(.large)
                }
            }
            .padding(24)
        }
        .task(id: model.meta?.userId) {
            if model.isBiometricUnlockAvailable, !didTryBiometrics {
                didTryBiometrics = true
                unlockWithBiometrics()
            } else {
                isFocused = true
            }
        }
    }

    private func unlock() {
        guard !password.isEmpty, !isWorking else { return }
        isWorking = true
        error = nil
        Task {
            defer { isWorking = false }
            do {
                try await model.unlock(masterPassword: password)
            } catch {
                self.error = (error as? LocalizedError)?.errorDescription ?? error.localizedDescription
                isFocused = true
            }
        }
    }

    private func unlockWithBiometrics() {
        Task {
            do {
                try await model.unlockWithBiometrics()
            } catch {
                isFocused = true
            }
        }
    }
}

private struct AutoFillListView: View {
    @Environment(AutoFillModel.self) private var model
    @State private var search = ""

    var body: some View {
        let suggestions = model.suggestions
        let query = search.lowercased()
        let others = model.logins.filter { query.isEmpty || $0.searchText.contains(query) }
        let passkeys = model.passkeyChoices
        List {
            if search.isEmpty && !passkeys.isEmpty {
                Section("Passkeys") {
                    ForEach(passkeys) { choice in
                        Button {
                            model.select(choice)
                        } label: {
                            Label {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(choice.login.name).foregroundStyle(.primary).lineLimit(1)
                                    Text(choice.passkey.userName ?? choice.passkey.rpId)
                                        .font(.subheadline).foregroundStyle(.secondary).lineLimit(1)
                                }
                            } icon: {
                                Image(systemName: "person.badge.key")
                            }
                        }
                    }
                }
            }
            if search.isEmpty {
                Section {
                    if suggestions.isEmpty {
                        Text("No saved login matches this website. Search all logins below.")
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                    ForEach(suggestions) { LoginRow(login: $0) }
                } header: {
                    if let host = model.targetHost {
                        Text("Logins for \(host)")
                    } else {
                        Text("Suggestions")
                    }
                }
            }
            Section(search.isEmpty ? "All logins" : "Results") {
                ForEach(others) { LoginRow(login: $0) }
            }
        }
        .overlay {
            if model.logins.isEmpty {
                ContentUnavailableView("No logins", systemImage: "tray", description: Text("Add logins in the SecretDoor app."))
            } else if !search.isEmpty && others.isEmpty {
                ContentUnavailableView.search(text: search)
            }
        }
        .searchable(text: $search, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search logins")
        .navigationTitle(model.meta.map(\.displayName) ?? "SecretDoor")
        .navigationBarTitleDisplayMode(.inline)
    }
}

private struct LoginRow: View {
    @Environment(AutoFillModel.self) private var model
    let login: CipherView

    var body: some View {
        Button {
            model.select(login)
        } label: {
            HStack(spacing: 12) {
                Image("ArtLogin")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 32, height: 32)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(login.name).foregroundStyle(.primary).lineLimit(1)
                    if !login.login.username.isEmpty {
                        Text(login.login.username).font(.subheadline).foregroundStyle(.secondary).lineLimit(1)
                    }
                }
                Spacer()
                if login.reprompt {
                    Image(systemName: "lock").foregroundStyle(.secondary)
                }
            }
        }
    }
}


/// Asks whether to save the password iOS saw being entered, as a new login or as a new password
/// for a login that is already saved.
private struct AutoFillSaveView: View {
    @Environment(AutoFillModel.self) private var model
    @State private var name = ""
    @State private var username = ""
    @State private var password = ""
    @State private var isRevealed = false
    @State private var error: String?

    var body: some View {
        let existing = model.existingLogin
        let request = model.saveRequest
        Form {
            if let existing {
                Section {
                    if existing.login.password == (request?.password ?? "") {
                        Text("This login is already saved as \(existing.name).")
                    } else {
                        Text("A login for this website and user name is saved as \(existing.name). Saving replaces its password.")
                    }
                }
            }
            Section("Website") {
                Text(model.targetHost ?? request?.serviceIdentifier ?? "")
            }
            Section {
                if existing == nil {
                    TextField("Name", text: $name)
                }
                TextField("Username", text: $username)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                HStack {
                    Group {
                        if isRevealed {
                            TextField("Password", text: $password)
                        } else {
                            SecureField("Password", text: $password)
                        }
                    }
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    Button {
                        isRevealed.toggle()
                    } label: {
                        Image(systemName: isRevealed ? "eye.slash" : "eye").foregroundStyle(.secondary)
                    }
                    .buttonStyle(.borderless)
                }
            }
            if let error {
                Section { Text(error).foregroundStyle(.red) }
            }
            Section {
                Button(existing == nil ? "Save login" : "Update password") { save(existing: existing) }
                    .disabled(password.isEmpty || (existing == nil && name.trimmingCharacters(in: .whitespaces).isEmpty))
            }
        }
        .navigationTitle(existing == nil ? "Save password" : "Update password")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            guard let request, name.isEmpty, password.isEmpty else { return }
            name = request.title?.isEmpty == false ? (request.title ?? "") : (model.targetHost ?? request.serviceIdentifier)
            username = request.username
            password = request.password
        }
    }

    private func save(existing: CipherView?) {
        do {
            try model.save(
                name: name.trimmingCharacters(in: .whitespaces),
                username: username,
                password: password,
                replacing: existing
            )
        } catch {
            self.error = (error as? LocalizedError)?.errorDescription ?? error.localizedDescription
        }
    }
}

/// The master password prompt for protected items, and errors.
private struct RepromptAlerts: ViewModifier {
    @Environment(AutoFillModel.self) private var model
    @State private var password = ""
    @State private var isWrong = false

    func body(content: Content) -> some View {
        content
            .alert(
                "Master password re-prompt",
                isPresented: Binding(get: { model.pendingReprompt != nil }, set: { if !$0 { model.pendingReprompt = nil } })
            ) {
                SecureField("Master password", text: $password)
                Button("Continue") {
                    let entered = password
                    password = ""
                    Task { isWrong = !(await model.confirmReprompt(masterPassword: entered)) }
                }
                Button("Cancel", role: .cancel) { password = "" }
            } message: {
                Text("This login is protected. Enter your master password to use it.")
            }
            .alert("Invalid master password", isPresented: $isWrong) {
                Button("OK", role: .cancel) {}
            }
            .alert(
                "Something went wrong",
                isPresented: Binding(get: { model.errorMessage != nil }, set: { if !$0 { model.errorMessage = nil } })
            ) {
                Button("OK", role: .cancel) {}
            } message: {
                Text(model.errorMessage ?? "")
            }
    }
}

/// Asks where to save the passkey a website wants to create.
private struct AutoFillRegistrationView: View {
    @Environment(AutoFillModel.self) private var model
    @State private var replacing: CipherView?

    var body: some View {
        List {
            Section {
                LabeledContent("Website", value: model.registration?.rpId ?? "")
                LabeledContent("Username", value: model.registration?.userName ?? "")
            }
            Section {
                Button {
                    model.register(in: nil)
                } label: {
                    Label("Save passkey as new login", systemImage: "plus")
                }
            }
            if !model.registrationCandidates.isEmpty {
                Section("Add to an existing login") {
                    ForEach(model.registrationCandidates) { login in
                        Button {
                            if login.login.passkeys.isEmpty { model.register(in: login) } else { replacing = login }
                        } label: {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(login.name).foregroundStyle(.primary)
                                if !login.login.username.isEmpty {
                                    Text(login.login.username).font(.subheadline).foregroundStyle(.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
        .navigationTitle("Save passkey")
        .navigationBarTitleDisplayMode(.inline)
        .alert("Overwrite passkey?", isPresented: Binding(get: { replacing != nil }, set: { if !$0 { replacing = nil } })) {
            Button("Overwrite", role: .destructive) {
                if let replacing { model.register(in: replacing) }
                replacing = nil
            }
            Button("Cancel", role: .cancel) { replacing = nil }
        } message: {
            Text("This login already has a passkey.")
        }
    }
}
