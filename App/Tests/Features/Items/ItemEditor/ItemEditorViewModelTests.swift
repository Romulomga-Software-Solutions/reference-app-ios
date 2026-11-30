import Foundation
@testable import ReferenceApp
import Testing

/// `ItemEditorViewModel` (`Features/Items/ItemEditor/`): the latch, the validation, the failed save that keeps the
/// sheet and says so, and the form's read-once. The rollback of a failed save is the store's.
@MainActor
struct ItemEditorViewModelTests {
    private let store = ReferenceAppStoreMock()

    @Test func aSecondTapAfterASaveIsIgnored() {
        let viewModel = ItemEditorViewModel(itemID: nil, store: store)
        viewModel.title = "Comprar pão"

        #expect(viewModel.save())
        #expect(!viewModel.save(), "a second tap after the sheet started closing is ignored")
        #expect(store.items().count == 1)
    }

    @Test func aBlankTitleCannotBeSaved() {
        let viewModel = ItemEditorViewModel(itemID: nil, store: store)
        viewModel.title = "   "

        #expect(!viewModel.canSave)
        #expect(!viewModel.save())
        #expect(store.saveCount == 0)
    }

    @Test func aFailedSaveKeepsTheTextAndCanBeTriedAgain() {
        let viewModel = ItemEditorViewModel(itemID: nil, store: store)
        viewModel.title = "Comprar pão"
        store.failsSave = true

        #expect(!viewModel.save(), "the sheet stays open")
        #expect(viewModel.title == "Comprar pão")
        #expect(viewModel.notice == .saveFailed)

        store.failsSave = false
        #expect(viewModel.save())
        #expect(store.items().map(\.title) == ["Comprar pão"])
    }

    @Test func editingReadsOnceAndSavesTheItem() throws {
        let item = try #require(store.createItem(title: "Antigo", note: ""))
        let viewModel = ItemEditorViewModel(itemID: item.id, store: store)
        viewModel.load()
        #expect(viewModel.title == "Antigo")

        viewModel.title = "Novo"
        viewModel.load()
        #expect(viewModel.title == "Novo", "coming back from a picker doesn't wipe what was typed")

        #expect(viewModel.save())
        #expect(store.item(id: item.id)?.title == "Novo")
    }

    @Test func aLinkToAMissingItemSaysSoAndNeverCreatesOne() {
        let viewModel = ItemEditorViewModel(itemID: UUID(), store: store)
        viewModel.load()
        viewModel.title = "Comprar pão"

        #expect(viewModel.isMissing)
        #expect(!viewModel.canSave)
        #expect(!viewModel.save())
        #expect(store.items().isEmpty, "a deleted item never comes back as a new one")
    }

    @Test func anItemDeletedWhileEditingIsNotRecreated() throws {
        let item = try #require(store.createItem(title: "Antigo", note: ""))
        let viewModel = ItemEditorViewModel(itemID: item.id, store: store)
        viewModel.load()
        store.deleteItem(id: item.id)
        viewModel.title = "Novo"

        #expect(!viewModel.save())
        #expect(viewModel.isMissing)
        #expect(store.items().isEmpty)
    }

    /// The picker's item replaces the title and the note, and nothing is saved until Salvar.
    @Test func copyingAnotherItemFillsTheFormWithoutSaving() throws {
        let source = try #require(store.createItem(title: "Modelo", note: "Com a anotação"))
        let viewModel = ItemEditorViewModel(itemID: nil, store: store)
        viewModel.load()
        viewModel.title = "Digitado"

        viewModel.copy(from: source)

        #expect(viewModel.title == "Modelo")
        #expect(viewModel.note == "Com a anotação")
        #expect(store.items().count == 1, "copying saves nothing")
    }

    @Test func theScreenTitleSaysNewItemOrEditItem() throws {
        let newItem = ItemEditorViewModel(itemID: nil, store: store)
        #expect(String(localized: newItem.screenTitle) == "Novo item")

        let item = try #require(store.createItem(title: "Antigo", note: ""))
        let existing = ItemEditorViewModel(itemID: item.id, store: store)
        #expect(String(localized: existing.screenTitle) == "Editar item")
    }
}
