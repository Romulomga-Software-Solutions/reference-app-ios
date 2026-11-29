import Foundation
import Observation

/// The items to copy from, for the editor's "Copiar de outro item": every item but the one being edited, read from the
/// store's stream while the sheet is open. Picking hands the item back to the editor (the screen's `finish(with:)`).
@MainActor
@Observable
final class ItemPickerViewModel {
    /// `nil` until the stream's first value.
    private(set) var items: [Item]?

    @ObservationIgnored private let excluding: UUID?
    @ObservationIgnored private let store: ReferenceAppStore

    /// Reads nothing (see `ItemListViewModel`).
    init(excluding: UUID?, store: ReferenceAppStore) {
        self.excluding = excluding
        self.store = store
    }

    func observe() async {
        for await items in store.values(of: .items, { [store] in store.items() }) {
            self.items = items.filter { $0.id != excluding }
        }
    }
}
