import SwiftUI

/// "Check password for data breaches", as on Android.
struct BreachCheckButton: View {
    let password: String
    /// Told the checked password and how often it was found.
    var onResult: ((String, Int) -> Void)?
    @State private var isChecking = false
    @State private var result: String?

    var body: some View {
        Button {
            check()
        } label: {
            HStack {
                Label("Check password for data breaches", systemImage: "exclamationmark.shield")
                if isChecking {
                    Spacer()
                    ProgressView()
                }
            }
        }
        .buttonStyle(.borderless)
        .disabled(password.isEmpty || isChecking)
        .alert("Data breach check", isPresented: Binding(get: { result != nil }, set: { if !$0 { result = nil } })) {
            Button("OK", role: .cancel) {}
        } message: {
            Text(result ?? "")
        }
    }

    private func check() {
        let password = password
        isChecking = true
        Task {
            defer { isChecking = false }
            do {
                let count = try await BreachChecker.count(of: password)
                onResult?(password, count)
                if count == 0 {
                    result = String(localized: "This password was not found in any known data breaches. It should be safe to use.")
                } else if count == 1 {
                    result = String(localized: "This password has been exposed 1 time in data breaches. You should change it.")
                } else {
                    result = String(localized: "This password has been exposed \(count) times in data breaches. You should change it.")
                }
            } catch {
                result = error.displayMessage
            }
        }
    }
}

/// "What makes a password strong?", the same advice as on Android.
struct PasswordGuidanceView: View {
    var body: some View {
        List {
            Section {
                Text("One of the best ways to create a secure and memorable password is to use a passphrase. Here\u{2019}s how:")
            } header: {
                Text("A secure, memorable password")
            }
            step("1. Choose three or four random words",
                 "Pick three or four random, unrelated words that you can easily remember. Think of **objects, places, or things** you like.")
            step("2. Combine those words together",
                 "Put the words together in any order to form your passphrase. **Use hyphens, spaces, or leave them as one long word**\u{2014}your choice!")
            step("3. Make it yours",
                 "**Add a number or symbol** to make it even stronger. Now you have a unique, secure, and memorable passphrase!")
        }
        .navigationTitle("Master password")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func step(_ title: LocalizedStringKey, _ text: LocalizedStringKey) -> some View {
        Section {
            VStack(alignment: .leading, spacing: 6) {
                Text(title).font(.headline)
                Text(text).foregroundStyle(.secondary)
            }
        }
    }
}
