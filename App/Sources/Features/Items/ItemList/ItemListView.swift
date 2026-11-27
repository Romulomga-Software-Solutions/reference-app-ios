import CoreKit
import DSKit
import SwiftUI

struct ItemListView: View {
    @Environment(AppCoordinator.self) private var coordinator

    @State private var viewModel: ItemListViewModel

    init(viewModel: ItemListViewModel) {
        _viewModel = State(wrappedValue: viewModel)
    }

    var body: some View {
        content
            .background(Color.background.ignoresSafeArea())
            .navigationTitle("Itens")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        coordinator.navigate(to: .itemEditor(itemID: nil))
                    } label: {
                        Label("Novo item", systemImage: Symbol.add)
                    }
                    .accessibilityIdentifier(A11yID.itemsAdd)
                }
            }
            .dsToast($viewModel.notice)
            .task { await viewModel.observe() }
    }

    @ViewBuilder
    private var content: some View {
        switch viewModel.items {
        case nil:
            // Not read yet: one frame, before the `.task` brings the rows.
            Color.clear

        case let items? where items.isEmpty:
            DSEmptyState(systemImage: Symbol.noItems, title: "Nenhum item", message: "Toque em + para criar o primeiro.")
                .frame(maxWidth: .infinity, maxHeight: .infinity)

        case let items?:
            List {
                ForEach(items) { item in
                    Button {
                        coordinator.navigate(to: .itemEditor(itemID: item.id))
                    } label: {
                        ItemRow(item: item)
                    }
                    .accessibilityIdentifier(A11yID.row(item.title))
                }
                .onDelete { offsets in
                    // The ids first: each delete replaces `items`, and the next offset would point at another row.
                    let ids = offsets.map { items[$0].id }

                    for id in ids {
                        viewModel.delete(id)
                    }
                }
            }
            .scrollContentBackground(.hidden)
        }
    }
}

private struct ItemRow: View {
    let item: Item

    var body: some View {
        VStack(alignment: .leading, spacing: DSSpacing.xxs) {
            Text(item.title)
                .font(DSTypography.body().weight(.semibold))

            if !item.note.isEmpty {
                Text(item.note)
                    .font(DSTypography.footnote())
            }
        }
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        Destination.resolve(.items, dependencies: .preview(seeded: true))
    }
    .environment(AppCoordinator())
}
#endif
