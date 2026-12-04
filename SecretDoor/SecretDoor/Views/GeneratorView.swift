import SwiftUI

/// Generator options, remembered between uses.
struct GeneratorSettings: Codable, Equatable {
    enum Mode: String, Codable, CaseIterable { case password, passphrase, username }

    var mode = Mode.password
    var password = PasswordOptions()
    var passphrase = PassphraseOptions()
    /// Optional so that settings saved by earlier versions still load.
    var username: UsernameOptions?

    var usernameOptions: UsernameOptions {
        get { username ?? UsernameOptions() }
        set { username = newValue }
    }

    static func load() -> GeneratorSettings {
        UserDefaults.standard.data(forKey: "generatorSettings")
            .flatMap { try? JSONDecoder().decode(GeneratorSettings.self, from: $0) } ?? GeneratorSettings()
    }

    func save() {
        if let data = try? JSONEncoder().encode(self) {
            UserDefaults.standard.set(data, forKey: "generatorSettings")
        }
    }

    func generate() -> String {
        switch mode {
        case .password: return PasswordGenerator.password(password)
        case .passphrase: return PasswordGenerator.passphrase(passphrase)
        case .username: return UsernameGenerator.username(usernameOptions)
        }
    }
}

struct GeneratorView: View {
    @Environment(AppModel.self) private var model
    @Environment(VaultSession.self) private var session
    @Environment(\.dismiss) private var dismiss
    /// Shows only the username types (from the item editor's username field).
    var usernameOnly = false
    /// When set, a "Use" button returns the generated value (from the item editor).
    var onUse: ((String) -> Void)?

    @State private var settings = GeneratorSettings.load()
    @State private var value = ""
    @State private var didCopy = false
    @State private var isSliding = false

    var body: some View {
        Form {
            Section {
                Text(value.isEmpty ? AttributedString("-") : colorized(value))
                    .font(.title3.monospaced())
                    .textSelection(.enabled)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.vertical, 6)
                HStack {
                    Button {
                        regenerate()
                        record()
                    } label: {
                        Label("Regenerate", systemImage: "arrow.clockwise")
                    }
                    Spacer()
                    Button {
                        record()
                        model.copy(value)
                        didCopy = true
                    } label: {
                        Label(didCopy ? "Copied" : "Copy", systemImage: didCopy ? "checkmark" : "doc.on.doc")
                    }
                }
                .buttonStyle(.borderless)
                .disabled(value.isEmpty)
            }

            if !usernameOnly {
                Section {
                    Picker("Type", selection: $settings.mode) {
                        Text("Password").tag(GeneratorSettings.Mode.password)
                        Text("Passphrase").tag(GeneratorSettings.Mode.passphrase)
                        Text("Username").tag(GeneratorSettings.Mode.username)
                    }
                    .pickerStyle(.segmented)
                }
            }

            switch settings.mode {
            case .password: passwordOptions
            case .passphrase: passphraseOptions
            case .username: usernameOptions
            }

            if onUse == nil {
                Section {
                    NavigationLink {
                        GeneratorHistoryView()
                    } label: {
                        Label("Password history", systemImage: "clock.arrow.circlepath")
                    }
                }
            }
        }
        .navigationTitle("Generator")
        .toolbar {
            if let onUse {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Use") {
                        record()
                        onUse(value)
                    }
                    .disabled(value.isEmpty)
                }
            }
        }
        .onAppear {
            if usernameOnly { settings.mode = .username }
            if value.isEmpty { regenerate() }
        }
        .onChange(of: settings) { _, new in
            var saved = new
            // Choosing a username for an item must not change the generator tab's type.
            if usernameOnly { saved.mode = GeneratorSettings.load().mode }
            saved.save()
            regenerate()
            if !isSliding { record() }
        }
        .sensoryFeedback(.success, trigger: didCopy) { _, new in new }
    }

    private var passwordOptions: some View {
        Section("Options") {
            VStack(alignment: .leading) {
                Text("Length: \(settings.password.length)")
                Slider(
                    value: Binding(get: { Double(settings.password.length) }, set: { settings.password.length = Int($0) }),
                    in: 5...128,
                    step: 1,
                    onEditingChanged: { editing in
                        isSliding = editing
                        if !editing { record() }
                    }
                )
            }
            Toggle("A–Z", isOn: $settings.password.uppercase)
            Toggle("a–z", isOn: $settings.password.lowercase)
            Toggle("0–9", isOn: $settings.password.numbers)
            Toggle("!@#$%^&*", isOn: $settings.password.special)
            if settings.password.numbers {
                Stepper("Minimum numbers: \(settings.password.minNumbers)", value: $settings.password.minNumbers, in: 1...9)
            }
            if settings.password.special {
                Stepper("Minimum special: \(settings.password.minSpecial)", value: $settings.password.minSpecial, in: 1...9)
            }
            Toggle("Avoid ambiguous characters", isOn: $settings.password.avoidAmbiguous)
        }
    }

    private var passphraseOptions: some View {
        Section("Options") {
            Stepper("Number of words: \(settings.passphrase.words)", value: $settings.passphrase.words, in: 3...20)
            LabeledContent("Word separator") {
                TextField("Separator", text: Binding(
                    get: { settings.passphrase.separator },
                    set: { settings.passphrase.separator = String($0.prefix(1)) }
                ))
                .multilineTextAlignment(.trailing)
                .frame(width: 60)
            }
            Toggle("Capitalize", isOn: $settings.passphrase.capitalize)
            Toggle("Include number", isOn: $settings.passphrase.includeNumber)
        }
    }

    private var usernameOptions: some View {
        Section("Options") {
            Picker("Username type", selection: $settings.usernameOptions.type) {
                ForEach(UsernameType.allCases) { Text($0.title).tag($0) }
            }
            switch settings.usernameOptions.type {
            case .plusAddressedEmail:
                TextField("Email (required)", text: $settings.usernameOptions.email)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            case .catchAllEmail:
                TextField("Domain name (required)", text: $settings.usernameOptions.domain)
                    .keyboardType(.URL)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            case .randomWord:
                Toggle("Capitalize", isOn: $settings.usernameOptions.capitalize)
                Toggle("Include number", isOn: $settings.usernameOptions.includeNumber)
            }
        }
    }

    /// Passwords and passphrases go into the password history; usernames do not.
    private func record() {
        guard settings.mode != .username, !value.isEmpty else { return }
        session.recordGenerated(value)
    }

    private func regenerate() {
        value = settings.generate()
        didCopy = false
    }

    /// Digits and symbols in colour, as in the Android app.
    private func colorized(_ text: String) -> AttributedString {
        var result = AttributedString()
        for character in text {
            var part = AttributedString(String(character))
            if character.isNumber {
                part.foregroundColor = .blue
            } else if !character.isLetter {
                part.foregroundColor = .red
            }
            result += part
        }
        return result
    }
}

struct GeneratorHistoryView: View {
    @Environment(AppModel.self) private var model
    @Environment(VaultSession.self) private var session
    @State private var entries: [GeneratedPassword] = []
    @State private var confirmsClear = false
    @State private var error: String?

    var body: some View {
        List {
            ForEach(Array(entries.enumerated()), id: \.offset) { _, entry in
                HStack {
                    VStack(alignment: .leading) {
                        Text(entry.password).font(.body.monospaced()).textSelection(.enabled)
                        Text(entry.date.formatted(date: .abbreviated, time: .shortened))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                    Button {
                        model.copy(entry.password)
                    } label: {
                        Label("Copy", systemImage: "doc.on.doc").labelStyle(.iconOnly)
                    }
                    .buttonStyle(.borderless)
                }
            }
        }
        .overlay {
            if entries.isEmpty {
                ContentUnavailableView("No passwords to list", systemImage: "clock.arrow.circlepath")
            }
        }
        .navigationTitle("Password history")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            Button("Clear") { confirmsClear = true }.disabled(entries.isEmpty)
        }
        .confirmationDialog("Clear password history?", isPresented: $confirmsClear, titleVisibility: .visible) {
            Button("Clear", role: .destructive) {
                do {
                    try session.clearGeneratorHistory()
                    entries = []
                } catch {
                    self.error = error.displayMessage
                }
            }
        }
        .onAppear { entries = session.generatorHistory }
        .errorAlert($error)
    }
}
