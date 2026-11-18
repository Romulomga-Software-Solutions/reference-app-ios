import DSKit
import SwiftUI

struct ItemEditorView: View {
    @Environment(\.dismiss) private var dismiss

    @State private var viewModel: ItemEditorViewModel
    @State private var focusedOnce = false
    @FocusState private var titleFocused: Bool

    init(viewModel: @autoclosure @escaping () -> ItemEditorViewModel) {
        _viewModel = State(wrappedValue: viewModel())
    }

    var body: some View {
        Group {
            if viewModel.isMissing {
                DSEmptyState(systemImage: Symbol.missingItem, title: "Item não encontrado", message: "Ele pode ter sido apagado.")
            } else {
                Form {
                    TextField("Título", text: $viewModel.title)
                        .focused($titleFocused)
                        .accessibilityIdentifier(A11yID.itemTitle)

                    TextField("Anotação (opcional)", text: $viewModel.note, axis: .vertical)
                }
            }
        }
        .navigationTitle(viewModel.screenTitle)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("Cancelar") { dismiss() }
            }

            ToolbarItem(placement: .confirmationAction) {
                Button("Salvar") {
                    if viewModel.save() {
                        dismiss()
                    }
                }
                .disabled(!viewModel.canSave)
                .accessibilityIdentifier(A11yID.itemSave)
            }
        }
        .dsToast($viewModel.notice)
        .task { viewModel.load() }
        .onAppear {
            // Focus is the view's: only when the sheet first opens on a new item.
            guard !focusedOnce else { return }
            focusedOnce = true
            titleFocused = viewModel.isNew
        }
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        Destination.resolve(.itemEditor(itemID: nil), dependencies: .preview())
    }
}
#endif
