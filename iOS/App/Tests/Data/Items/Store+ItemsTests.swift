import Foundation
import Testing
@testable import ReferenceApp

/// The items in the store (`Data/Items/`): what goes in comes back as the business model, the writes apply and enforce
/// the title rule (the rule itself is `ItemTitle`'s, tested in `Tests/Domain/`) and log only what was saved.
@MainActor
struct StoreItemsTests {
    private let store = ReferenceAppStoreMock()

    @Test func creatingSavesTheNormalizedTitleAndLogsIt() {
        store.createItem(title: "  Comprar pão ", note: " ")

        #expect(store.items().map(\.title) == ["Comprar pão"])
        #expect(store.items().map(\.note) == [""])
        #expect(store.recorded.events == [.init("item_created", ["has_note": false])])
    }

    @Test func aTitleTheRuleRefusesIsNeverSaved() throws {
        #expect(store.createItem(title: "   ", note: "") == nil)
        #expect(store.createItem(title: String(repeating: "a", count: ItemTitle.maxLength + 1), note: "") == nil)

        var item = try #require(store.createItem(title: "Comprar pão", note: ""))
        item.title = " "

        #expect(!store.update(item))
        #expect(store.items().map(\.title) == ["Comprar pão"])
        #expect(store.saveCount == 1, "only the valid create reached the database")
    }

    @Test func aCreateThatFailsLogsNoEvent() {
        store.failsSave = true

        store.createItem(title: "Comprar pão", note: "")

        #expect(store.recorded.events.isEmpty)
    }

    @Test func whatIsSavedComesBackAsTheSameItem() throws {
        let created = try #require(store.createItem(title: "Comprar pão", note: "Integral"))

        #expect(store.item(id: created.id) == created)
        #expect(store.items() == [created])
    }

    @Test func updatingAppliesTheTitleRule() throws {
        var item = try #require(store.createItem(title: "Antigo", note: ""))
        item.title = "  Novo "
        item.note = " Nota "

        #expect(store.update(item))
        #expect(store.item(id: item.id)?.title == "Novo")
        #expect(store.item(id: item.id)?.note == "Nota")
    }

    @Test func anItemThatIsGoneIsNeitherUpdatedNorDeleted() {
        let gone = Item(id: UUID(), title: "Fantasma", note: "", createdAt: .distantPast)

        #expect(!store.update(gone))
        #expect(!store.deleteItem(id: gone.id))
        #expect(store.saveCount == 0, "nothing reached the database")
    }
}
