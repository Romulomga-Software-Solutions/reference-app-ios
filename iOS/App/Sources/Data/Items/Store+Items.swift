import Foundation
import SwiftData

extension StoreSubject {
    /// The items list: the items, and nothing else.
    static let items = StoreSubject(ItemRecord.self)
}

/// The items: lookups, writes and the conversion, in business models (`Item`) on the way in and out; only this file
/// sees both `Item` and `ItemRecord`. The analytics event goes only
/// after the save worked.
extension ReferenceAppStore {
    // MARK: - Lookups

    /// Newest first.
    func items() -> [Item] {
        let descriptor = FetchDescriptor<ItemRecord>(sortBy: [SortDescriptor(\.createdAt, order: .reverse)])
        return ((try? context.fetch(descriptor)) ?? []).map(\.item)
    }

    func item(id: UUID) -> Item? {
        record(id: id)?.item
    }

    // MARK: - Writes

    /// Nil for a title the rule refuses: every write path (a screen, an App Intent, the sync) goes through here.
    @discardableResult
    func createItem(title: String, note: String) -> Item? {
        guard ItemTitle.isValid(title) else { return nil }

        let record = ItemRecord(title: ItemTitle.normalized(title), note: Self.trimmed(note))
        context.insert(record)
        guard save() else { return nil }

        analytics.log(.itemCreated(hasNote: !record.note.isEmpty))
        return record.item
    }

    /// False when it is gone, the title is refused or the save failed.
    @discardableResult
    func update(_ item: Item) -> Bool {
        guard ItemTitle.isValid(item.title), let record = record(id: item.id) else { return false }

        record.title = ItemTitle.normalized(item.title)
        record.note = Self.trimmed(item.note)
        return save()
    }

    /// False when it is gone or the save failed.
    @discardableResult
    func deleteItem(id: UUID) -> Bool {
        guard let record = record(id: id) else { return false }

        context.delete(record)
        return save()
    }

    // MARK: - Records

    private func record(id: UUID) -> ItemRecord? {
        var descriptor = FetchDescriptor<ItemRecord>(predicate: #Predicate { $0.id == id })
        descriptor.fetchLimit = 1
        return try? context.fetch(descriptor).first
    }

    private static func trimmed(_ text: String) -> String {
        text.trimmingCharacters(in: .whitespacesAndNewlines)
    }
}

// MARK: - Conversion

extension ItemRecord {
    var item: Item {
        Item(id: id, title: title, note: note, createdAt: createdAt)
    }
}
