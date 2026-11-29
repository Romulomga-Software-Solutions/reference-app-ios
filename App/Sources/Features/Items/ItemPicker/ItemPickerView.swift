import DSKit
import SwiftUI

struct ItemPickerView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(AppCoordinator.self) private var coordinator

    @State private var viewModel: ItemPickerViewModel

    init(viewModel: ItemPickerViewModel) {
        _viewModel = State(wrappedValue: viewModel)
    }

    var body: some View {
        content
            .navigationTitle("Copiar de outro item")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancelar") { dismiss() }
                }
            }
            .task { await viewModel.observe() }
    }

    @ViewBuilder private var content: some View {
        switch viewModel.items {
        case nil:
            Color.clear

        case let items? where items.isEmpty:
            DSEmptyState(systemImage: Symbol.noItems, title: "Nenhum outro item", message: "Crie mais um item para copiar dele.")
                .frame(maxWidth: .infinity, maxHeight: .infinity)

        case let items?:
            List(items) { item in
                Button {
                    // Back to the editor that opened this sheet, which copies it (DECISOES 49).
                    coordinator.finish(with: item)
                } label: {
                    ItemRow(title: item.title, note: item.note)
                }
                .accessibilityIdentifier(A11yID.row(item.title))
            }
        }
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        Destination.resolve(.itemPicker(excluding: nil), dependencies: .preview(seeded: true))
    }
    .environment(AppCoordinator())
}
#endif
