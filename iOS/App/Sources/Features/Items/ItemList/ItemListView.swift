import CoreKit
import DSKit
import SwiftUI

struct ItemListView: View {
    @Environment(AppCoordinator.self) private var coordinator

    @State private var viewModel: ItemListViewModel

    init(viewModel: @autoclosure @escaping () -> ItemListViewModel) {
        _viewModel = State(wrappedValue: viewModel())
    }

    var body: some View {
        content
            .screenBackground()
            .navigationTitle("Itens")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        coordinator.navigate(to: .item(.editor(itemID: nil)))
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
        if viewModel.rows.isEmpty {
            DSEmptyState(systemImage: Symbol.noItems, title: "Nenhum item", message: "Toque em + para criar o primeiro.")
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        } else {
            List {
                ForEach(viewModel.rows) { row in
                    Button {
                        coordinator.navigate(to: .item(.editor(itemID: row.id)))
                    } label: {
                        ItemRow(row: row)
                    }
                    .accessibilityIdentifier(A11yID.row(row.title))
                }
                .onDelete { offsets in
                    for index in offsets {
                        viewModel.delete(viewModel.rows[index].id)
                    }
                }
            }
            .scrollContentBackground(.hidden)
        }
    }
}

private struct ItemRow: View {
    let row: ItemListViewModel.Row

    var body: some View {
        VStack(alignment: .leading, spacing: DSSpacing.xxs) {
            Text(row.title)
                .font(DSTypography.body().weight(.semibold))

            if !row.note.isEmpty {
                Text(row.note)
                    .font(DSTypography.footnote())
            }
        }
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        ItemsFeatureBuilder.buildList(dependencies: .preview(seeded: true))
    }
    .environment(AppCoordinator())
}
#endif
