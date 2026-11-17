import Foundation

/// The way between the business type and the kept one. Only `Data/` sees both.
extension ItemRecord {
    var item: Item {
        Item(id: id, title: title, note: note, createdAt: createdAt)
    }
}
