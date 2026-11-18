import DSKit
import Foundation
import Observation

/// A new or edited item. A form: reads once when it opens, by value, and doesn't listen to the stream.
@MainActor
@Observable
final class ItemEditorViewModel {
    var title = ""
    var note = ""

    let itemID: UUID?

    /// Shown once by the screen (a failed save).
    var notice: DSToastMessage?

    /// One-way latch: after a save that worked, a second tap is ignored; one that failed can be tried again.
    @ObservationIgnored private var isClosing = false
    @ObservationIgnored private var loaded = false
    @ObservationIgnored private let store: ReferenceAppStore

    init(itemID: UUID?, store: ReferenceAppStore) {
        self.itemID = itemID
        self.store = store
    }

    var isNew: Bool {
        itemID == nil
    }

    var screenTitle: String {
        isNew ? "Novo item" : "Editar item"
    }

    var canSave: Bool {
        ItemTitle.isValid(title)
    }

    /// The screen's `.task`. Only the first call reads: coming back from a picker must not wipe what was typed.
    func load() {
        guard !loaded else { return }
        loaded = true

        if let itemID, let item = store.item(id: itemID) {
            title = item.title
            note = item.note
        }
    }

    /// True when it saved and the sheet can close. A failed save keeps what was typed and says so.
    func save() -> Bool {
        guard !isClosing, canSave else { return false }

        let saved: Bool
        if let itemID, var item = store.item(id: itemID) {
            item.title = title
            item.note = note
            saved = store.update(item)
        } else {
            saved = store.createItem(title: title, note: note) != nil
        }

        isClosing = saved
        if !saved {
            notice = .saveFailed
        }
        return saved
    }
}
