import CoreKitTesting
import Foundation
import Testing
@testable import ReferenceApp

/// `TabBadgesViewModel` (`Features/TabBadges/`): the numbers the tab shell draws.
@MainActor
struct TabBadgesViewModelTests {
    private let store = ReferenceAppStoreMock()

    @Test func nothingIsReadBeforeObserving() {
        store.createItem(title: "Antes", note: "")

        #expect(TabBadgesViewModel(store: store).items == 0)
    }

    @Test func theBadgeFollowsTheItems() async throws {
        let viewModel = TabBadgesViewModel(store: store)
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        store.createItem(title: "Um", note: "")
        let second = try #require(store.createItem(title: "Dois", note: ""))
        #expect(await eventually { viewModel.items == 2 })

        store.deleteItem(id: second.id)
        #expect(await eventually { viewModel.items == 1 })
    }
}
