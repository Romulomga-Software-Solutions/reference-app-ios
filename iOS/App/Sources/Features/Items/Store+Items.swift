import TesteAppRules
import Foundation

/// The writes of items. Telemetry goes only after the save worked.
extension TesteAppStore {
    @discardableResult
    func createItem(title: String, note: String) -> Item? {
        let item = Item(title: ItemTitle.normalized(title), note: note.trimmingCharacters(in: .whitespacesAndNewlines))
        context.insert(item)
        guard save() else { return nil }
        telemetry.log(.itemCreated(hasNote: !item.note.isEmpty))
        return item
    }

    func update(_ item: Item, title: String, note: String) -> Bool {
        item.title = ItemTitle.normalized(title)
        item.note = note.trimmingCharacters(in: .whitespacesAndNewlines)
        return save()
    }

    @discardableResult
    func delete(_ item: Item) -> Bool {
        context.delete(item)
        return save()
    }
}
