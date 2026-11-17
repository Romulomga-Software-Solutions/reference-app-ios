import Foundation
import Testing
@testable import TesteApp

/// The writes of items (`Features/Items/Store+Items.swift`). The title rule itself is `ItemTitle`'s, tested in the
/// rules package; here, that the write applies it and logs only what was saved.
@MainActor
struct StoreItemsTests {
    private let store = TesteAppStoreMock()

    @Test func creatingSavesTheNormalizedTitleAndLogsIt() {
        store.createItem(title: "  Comprar pão ", note: " ")

        #expect(store.items().map(\.title) == ["Comprar pão"])
        #expect(store.items().map(\.note) == [""])
        #expect(store.telemetrySpy.events == ["item_created"])
    }

    @Test func aCreateThatFailsLogsNoEvent() {
        store.failsSave = true

        store.createItem(title: "Comprar pão", note: "")

        #expect(store.telemetrySpy.events.isEmpty)
    }
}
