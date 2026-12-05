import SwiftUI
import UniformTypeIdentifiers

/// A file picked on the edit screen, attached when the item is saved.
private struct PendingAttachment: Identifiable {
    let id = UUID()
    let fileName: String
    let content: Data
}

struct ItemEditView: View {
    @Environment(VaultSession.self) private var session
    @Environment(\.dismiss) private var dismiss
    @State private var cipher: CipherView
    let isNew: Bool
    @State private var error: String?
    @State private var showsGenerator = false
    @State private var showsUsernameGenerator = false
    @State private var showsNewFolder = false
    @State private var pendingAttachments: [PendingAttachment] = []
    @State private var isPickingAttachment = false
    @State private var removedAttachmentIds: Set<String> = []
    @State private var showsDiscardConfirmation = false
    private let original: CipherView

    init(cipher: CipherView, isNew: Bool) {
        _cipher = State(initialValue: cipher)
        original = cipher
        self.isNew = isNew
    }

    var body: some View {
        Form {
            Section {
                TextField("Name", text: $cipher.name)
                Picker("Folder", selection: $cipher.folderId) {
                    Text("No folder").tag(String?.none)
                    ForEach(session.folders) { folder in
                        Text(folder.name).tag(Optional(folder.id))
                    }
                }
                Button {
                    showsNewFolder = true
                } label: {
                    Label("Add folder", systemImage: "folder.badge.plus")
                }
                Toggle("Favorite", isOn: $cipher.isFavorite)
                Toggle("Master password re-prompt", isOn: $cipher.reprompt)
            }

            switch cipher.type {
            case .login: loginSections
            case .secureNote: EmptyView()
            default: sectionFields
            }

            Section("Notes") {
                TextField("Notes", text: $cipher.notes, axis: .vertical)
                    .lineLimit(3...12)
            }

            customFieldsSection

            attachmentsSection
        }
        .navigationTitle(isNew ? Text("New \(cipher.type.title.lowercased())") : Text("Edit item"))
        .navigationBarTitleDisplayMode(.inline)
        .interactiveDismissDisabled(hasChanges)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("Cancel") {
                    if hasChanges { showsDiscardConfirmation = true } else { dismiss() }
                }
            }
            ToolbarItem(placement: .confirmationAction) {
                Button("Save", action: save)
                    .disabled(cipher.name.trimmingCharacters(in: .whitespaces).isEmpty)
            }
        }
        .confirmationDialog("Discard your changes?", isPresented: $showsDiscardConfirmation, titleVisibility: .visible) {
            Button("Discard changes", role: .destructive) { dismiss() }
        }
        .sheet(isPresented: $showsUsernameGenerator) {
            NavigationStack {
                GeneratorView(usernameOnly: true) { generated in
                    cipher.login.username = generated
                    showsUsernameGenerator = false
                }
            }
            .environment(session)
        }
        .sheet(isPresented: $showsGenerator) {
            NavigationStack {
                GeneratorView { generated in
                    cipher.login.password = generated
                    showsGenerator = false
                }
            }
            .environment(session)
        }
        .fileImporter(isPresented: $isPickingAttachment, allowedContentTypes: [.item]) { result in
            do {
                let url = try result.get()
                let data = try readPickedFile(url)
                guard data.count <= 100 * 1024 * 1024 else { throw CocoaError(.fileReadTooLarge) }
                pendingAttachments.append(PendingAttachment(fileName: url.lastPathComponent, content: data))
            } catch {
                self.error = error.displayMessage
            }
        }
        .errorAlert($error)
        .newFolderAlert(isPresented: $showsNewFolder) { cipher.folderId = $0.id }
    }

    /// Files already attached to the item; removing one takes effect when the item is saved.
    private var existingAttachments: [AttachmentView] {
        guard !isNew else { return [] }
        return (session.cipher(id: cipher.id)?.attachments ?? []).filter { !removedAttachmentIds.contains($0.id) }
    }

    private var hasChanges: Bool { cipher != original || !pendingAttachments.isEmpty || !removedAttachmentIds.isEmpty }

    /// Files chosen here are encrypted and attached when the item is saved, the same as on Android.
    @ViewBuilder private var attachmentsSection: some View {
        Section("Attachments") {
            ForEach(existingAttachments) { attachment in
                HStack {
                    Label(attachment.fileName, systemImage: "doc")
                    Spacer()
                    if let size = attachment.sizeName {
                        Text(size).foregroundStyle(.secondary).font(.caption)
                    }
                    Button {
                        removedAttachmentIds.insert(attachment.id)
                    } label: {
                        Image(systemName: "xmark.circle.fill").foregroundStyle(.secondary)
                    }
                    .buttonStyle(.borderless)
                    .accessibilityLabel("Remove")
                }
            }
            ForEach(pendingAttachments) { attachment in
                HStack {
                    Label(attachment.fileName, systemImage: "doc")
                    Spacer()
                    Text(ByteCountFormatter.string(fromByteCount: Int64(attachment.content.count), countStyle: .file))
                        .foregroundStyle(.secondary)
                        .font(.caption)
                    Button {
                        pendingAttachments.removeAll { $0.id == attachment.id }
                    } label: {
                        Image(systemName: "xmark.circle.fill").foregroundStyle(.secondary)
                    }
                    .buttonStyle(.borderless)
                    .accessibilityLabel("Remove")
                }
            }
            Button {
                isPickingAttachment = true
            } label: {
                Label("Add file", systemImage: "paperclip")
            }
        }
    }

    @ViewBuilder private var loginSections: some View {
        Section("Login") {
            HStack {
                TextField("Username", text: $cipher.login.username)
                    .textContentType(.username)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                Button {
                    showsUsernameGenerator = true
                } label: {
                    Image(systemName: "wand.and.stars")
                }
                .buttonStyle(.borderless)
                .accessibilityLabel(Text("Generate username"))
            }
            HStack {
                PasswordField("Password", text: $cipher.login.password, isNewPassword: true)
                Button {
                    if cipher.login.password.isEmpty {
                        cipher.login.password = PasswordGenerator.password(GeneratorSettings.load().password)
                    } else {
                        showsGenerator = true
                    }
                } label: {
                    Image(systemName: "wand.and.stars")
                }
                .buttonStyle(.borderless)
                .accessibilityLabel(Text("Generate password"))
            }
            BreachCheckButton(password: cipher.login.password)
            TextField("Authenticator key (TOTP)", text: $cipher.login.totp)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .font(.body.monospaced())
            if !cipher.login.totp.isEmpty, TotpConfig(cipher.login.totp) == nil {
                Text("This is not a valid authenticator key.")
                    .font(.footnote)
                    .foregroundStyle(.red)
            }
        }
        if !cipher.login.passkeys.isEmpty {
            Section {
                ForEach(cipher.login.passkeys) { PasskeyRow(passkey: $0) }
                    .onDelete { cipher.login.passkeys.remove(atOffsets: $0) }
            } header: {
                Text("Passkey")
            } footer: {
                Text("Swipe left to remove a passkey. The website will then no longer accept it from SecretDoor.")
            }
        }
        Section {
            ForEach($cipher.login.uris) { $uri in
                HStack {
                    TextField("Website (URI)", text: $uri.uri)
                        .keyboardType(.URL)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    Menu {
                        Picker("Match detection", selection: $uri.match) {
                            Text("Default").tag(UriMatchType?.none)
                            ForEach(UriMatchType.allCases) { match in
                                Text(match.title).tag(Optional(match))
                            }
                        }
                    } label: {
                        Image(systemName: "slider.horizontal.3")
                    }
                    .accessibilityLabel(Text("Match detection"))
                }
            }
            .onDelete { cipher.login.uris.remove(atOffsets: $0) }
            Button {
                cipher.login.uris.append(LoginUriView(uri: ""))
            } label: {
                Label("Add website", systemImage: "plus")
            }
        } header: {
            Text("Websites")
        }
    }

    /// The fields to edit. Passport and license numbers have their own item types, so an
    /// identity only offers them when the item already holds a value (so nothing is lost).
    private var editableSectionFields: [SectionField] {
        cipher.type.sectionFields.filter { field in
            guard cipher.type == .identity,
                  field.key == "passportNumber" || field.key == "licenseNumber" else { return true }
            return !(original.section[field.key] ?? "").isEmpty
        }
    }

    @ViewBuilder private var sectionFields: some View {
        Section(cipher.type.title) {
            ForEach(editableSectionFields) { field in
                let binding = Binding(
                    get: { cipher.section[field.key] ?? "" },
                    set: { cipher.section[field.key] = $0 }
                )
                switch field.kind {
                case .secret where cipher.type == .sshKey, .multiline:
                    VStack(alignment: .leading) {
                        Text(field.label).font(.caption).foregroundStyle(.secondary)
                        TextField(field.label, text: binding, axis: .vertical)
                            .font(.footnote.monospaced())
                            .lineLimit(2...8)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                    }
                case .secret:
                    PasswordField(LocalizedStringKey(field.label), text: binding)
                case .number:
                    TextField(field.label, text: binding).keyboardType(.numberPad)
                case .email:
                    TextField(field.label, text: binding)
                        .keyboardType(.emailAddress)
                        .textInputAutocapitalization(.never)
                case .phone:
                    TextField(field.label, text: binding).keyboardType(.phonePad)
                case .text:
                    TextField(field.label, text: binding)
                }
            }
        }
    }

    @ViewBuilder private var customFieldsSection: some View {
        Section("Custom fields") {
            ForEach($cipher.fields) { $field in
                VStack(alignment: .leading, spacing: 6) {
                    HStack {
                        TextField("Field name", text: $field.name)
                            .font(.subheadline.bold())
                        Picker("Type", selection: $field.type) {
                            ForEach(FieldType.allCases.filter { $0 != .linked || field.type == .linked }) { type in
                                Text(type.title).tag(type)
                            }
                        }
                        .labelsHidden()
                    }
                    switch field.type {
                    case .boolean:
                        Toggle("Value", isOn: Binding(get: { field.value == "true" }, set: { field.value = $0 ? "true" : "false" }))
                    case .hidden:
                        PasswordField("Value", text: $field.value)
                    case .linked:
                        Text("Linked to another field of the item (kept as is).")
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    case .text:
                        TextField("Value", text: $field.value)
                    }
                }
            }
            .onDelete { cipher.fields.remove(atOffsets: $0) }
            Menu {
                ForEach(FieldType.allCases.filter { $0 != .linked }) { type in
                    Button(type.title) { cipher.fields.append(FieldView(type: type)) }
                }
            } label: {
                Label("Add field", systemImage: "plus")
            }
        }
    }

    private func save() {
        var cipher = cipher
        cipher.name = cipher.name.trimmingCharacters(in: .whitespaces)
        cipher.login.uris.removeAll { $0.uri.trimmingCharacters(in: .whitespaces).isEmpty }
        do {
            try session.save(cipher)
            if let stored = session.cipher(id: cipher.id) {
                for attachment in stored.attachments where removedAttachmentIds.contains(attachment.id) {
                    try session.deleteAttachment(attachment, of: stored)
                }
                removedAttachmentIds = []
            }
            var failed: [PendingAttachment] = []
            for attachment in pendingAttachments {
                do {
                    try session.addAttachment(to: cipher, fileName: attachment.fileName, content: attachment.content)
                } catch {
                    failed.append(attachment)
                }
            }
            if failed.isEmpty {
                dismiss()
            } else {
                // The item is saved; keep only the files that could not be attached.
                pendingAttachments = failed
                self.error = String(localized: "The item was saved, but these files could not be attached: \(failed.map(\.fileName).joined(separator: ", "))")
            }
        } catch {
            self.error = error.displayMessage
        }
    }
}
