import CoreKitTesting
import Foundation
import Testing
@testable import TesteApp

/// `ItemListViewModel` (`Features/Items/ItemList/`): what is the view model's. The order, the failed save and the
/// stream itself are the store's (`Tests/Data/TesteAppStoreTests.swift`).
@MainActor
struct ItemListViewModelTests {
    private let store = TesteAppStoreMock()

    @Test func theFirstFrameAlreadyHasTheRows() {
        store.createItem(title: "Comprar pão", note: "Integral")

        let viewModel = ItemListViewModel(store: store)

        #expect(viewModel.rows == [ItemListViewModel.Row(id: store.items()[0].id, title: "Comprar pão", note: "Integral")])
    }

    /// That `observe()` puts what the stream brings on screen. That every save reaches the stream is the store's rule
    /// (`aSaveMadeElsewhereReachesTheValuesStream`), not repeated here.
    @Test func observingPutsTheStreamOnScreen() async {
        let viewModel = ItemListViewModel(store: store)
        store.createItem(title: "Criado no editor", note: "")
        #expect(viewModel.rows.isEmpty, "the first frame was read before the save")

        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.rows.map(\.title) == ["Criado no editor"] })
    }

    @Test func aDeletedRowLeavesInTheSameFrame() throws {
        let item = try #require(store.createItem(title: "Sai", note: ""))
        let viewModel = ItemListViewModel(store: store)

        viewModel.delete(item.id)

        #expect(viewModel.rows.isEmpty)
    }

    @Test func aRowThatFailsToDeleteStays() throws {
        let item = try #require(store.createItem(title: "Fica", note: ""))
        let viewModel = ItemListViewModel(store: store)
        store.failsSave = true

        viewModel.delete(item.id)

        #expect(viewModel.rows.map(\.title) == ["Fica"])
        #expect(viewModel.notice == .saveFailed)
    }

    @Test func leavingTheScreenLetsTheViewModelGo() async {
        weak var weakViewModel: ItemListViewModel?
        var observing: Task<Void, Never>?

        do {
            let viewModel = ItemListViewModel(store: store)
            weakViewModel = viewModel
            observing = Task { await viewModel.observe() }
            await Task.yield()
        }

        observing?.cancel()
        await observing?.value

        #expect(await eventually { weakViewModel == nil })
    }
}
