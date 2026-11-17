import DSKit
import SwiftUI

struct SettingsView: View {
    @State private var viewModel: SettingsViewModel

    init(viewModel: @autoclosure @escaping () -> SettingsViewModel) {
        _viewModel = State(wrappedValue: viewModel())
    }

    var body: some View {
        Form {
            Section {
                Toggle("Enviar estatísticas de uso e falhas", isOn: $viewModel.analyticsEnabled)
            } footer: {
                Text("Só dados técnicos e contagens. Nada do que você digita sai do aparelho.")
            }

            Section {
                LabeledContent("Versão", value: viewModel.appVersion)
            }
        }
        .navigationTitle("Ajustes")
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        Destination.resolve(.settings, dependencies: .preview())
    }
}
#endif
