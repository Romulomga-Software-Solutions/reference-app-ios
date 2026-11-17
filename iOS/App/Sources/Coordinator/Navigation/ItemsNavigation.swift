import SwiftUI

/// Items: the list (a tab root) and the editor.
enum ItemDestination: Hashable {
    /// New (nil) or edited item.
    case editor(itemID: UUID?)

    var routeName: String {
        switch self {
        case .editor: "item_editor"
        }
    }
}

@MainActor
enum ItemsFeatureBuilder {
    static func buildList(dependencies: DependencyContainer) -> some View {
        ItemListView(viewModel: ItemListViewModel(store: dependencies.store))
    }

    @ViewBuilder
    static func build(for destination: ItemDestination, dependencies: DependencyContainer) -> some View {
        switch destination {
        case .editor(let itemID):
            ItemEditorView(viewModel: ItemEditorViewModel(itemID: itemID, store: dependencies.store))
        }
    }
}
