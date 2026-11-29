import CoreKitTesting
import Foundation
@testable import ReferenceApp
import Testing

/// `ItemListViewModel` (`Features/Items/ItemList/`): what is the view model's. The order, the failed save and the
/// stream itself are the store's (`Tests/Data/ReferenceAppStoreTests.swift`).
@MainActor
struct ItemListViewModelTests {
    private let store = ReferenceAppStoreMock()

    /// The view model is built again on every render of the parent: building it reads nothing, the stream does.
    @Test func nothingIsReadBeforeObservingAndTheRowsComeWithIt() async {
        store.createItem(title: "Comprar pão", note: "Integral")

        let viewModel = ItemListViewModel(store: store)
        #expect(viewModel.items == nil)

        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.items?.map(\.title) == ["Comprar pão"] })
    }

    /// That `observe()` puts what the stream brings on screen. That every save reaches the stream is the store's rule
    /// (`aSaveMadeElsewhereReachesTheValuesStream`), not repeated here.
    @Test func observingPutsTheStreamOnScreen() async {
        let viewModel = ItemListViewModel(store: store)
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }
        #expect(await eventually { viewModel.items == [] })

        store.createItem(title: "Criado no editor", note: "")

        #expect(await eventually { viewModel.items?.map(\.title) == ["Criado no editor"] })
    }

    @Test func aDeletedRowLeavesInTheSameFrame() throws {
        let item = try #require(store.createItem(title: "Sai", note: ""))
        let viewModel = ItemListViewModel(store: store)

        viewModel.delete(item.id)

        #expect(viewModel.items == [])
    }

    @Test func aRowThatFailsToDeleteStays() throws {
        let item = try #require(store.createItem(title: "Fica", note: ""))
        let viewModel = ItemListViewModel(store: store)
        store.failsSave = true

        viewModel.delete(item.id)

        #expect(viewModel.items?.map(\.title) == ["Fica"])
        #expect(viewModel.notice == .saveFailed)
    }

    @Test func leavingTheScreenLetsTheViewModelGo() async {
        weak var weakViewModel: ItemListViewModel?
        var observing: Task<Void, Never>?

        do {
            let viewModel = ItemListViewModel(store: store)
            weakViewModel = viewModel
            observing = Task { await viewModel.observe() }
            await waitUntil { viewModel.items != nil }
        }

        observing?.cancel()
        await observing?.value

        #expect(await eventually { weakViewModel == nil })
    }
}
