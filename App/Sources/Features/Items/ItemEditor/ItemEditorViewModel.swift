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

    /// The item to edit is gone (a link to a deleted item, or deleted elsewhere while the sheet was open): the sheet says
    /// so and never saves, so it can't bring the item back as a new one.
    private(set) var isMissing = false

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

    /// A resource, not a `String`: both texts reach the String Catalog (a `String` ternary gives Xcode only the first).
    var screenTitle: LocalizedStringResource {
        isNew ? "Novo item" : "Editar item"
    }

    var canSave: Bool {
        !isMissing && ItemTitle.isValid(title)
    }

    /// The screen's `.task`. Only the first call reads: coming back from a picker must not wipe what was typed.
    func load() {
        guard !loaded else { return }
        loaded = true

        guard let itemID else { return }

        if let item = store.item(id: itemID) {
            title = item.title
            note = item.note
        } else {
            isMissing = true
        }
    }

    /// What the picker handed back ("Copiar de outro item"): its title and note replace what is typed; nothing is
    /// saved until Salvar.
    func copy(from item: Item) {
        title = item.title
        note = item.note
    }

    /// True when it saved and the sheet can close. A failed save keeps what was typed and says so.
    func save() -> Bool {
        guard !isClosing, canSave else { return false }

        let saved: Bool
        if let itemID {
            guard var item = store.item(id: itemID) else {
                isMissing = true
                return false
            }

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
