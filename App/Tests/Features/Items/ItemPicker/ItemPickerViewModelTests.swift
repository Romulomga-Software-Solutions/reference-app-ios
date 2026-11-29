import CoreKitTesting
import Foundation
@testable import ReferenceApp
import Testing

/// `ItemPickerViewModel` (`Features/Items/ItemPicker/`): the items the editor can copy from. Handing the chosen one back
/// is CoreKit's (`Coordinator.finish(with:)`, `CoordinatorResultTests`); copying it, the editor's.
@MainActor
struct ItemPickerViewModelTests {
    private let store = ReferenceAppStoreMock()

    @Test func nothingIsReadBeforeObservingAndTheItemsComeWithIt() async {
        store.createItem(title: "Comprar pão", note: "")

        let viewModel = ItemPickerViewModel(excluding: nil, store: store)
        #expect(viewModel.items == nil)

        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.items?.map(\.title) == ["Comprar pão"] })
    }

    /// Copying an item onto itself would change nothing: the one being edited is not offered.
    @Test func theItemBeingEditedIsLeftOut() async throws {
        let editing = try #require(store.createItem(title: "Editando", note: ""))
        store.createItem(title: "Outro", note: "")

        let viewModel = ItemPickerViewModel(excluding: editing.id, store: store)
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.items?.map(\.title) == ["Outro"] })
    }
}
