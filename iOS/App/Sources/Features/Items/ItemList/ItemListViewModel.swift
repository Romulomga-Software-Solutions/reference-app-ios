import DSKit
import Foundation
import Observation

/// The list of items, read from the store's values stream while the screen is on. Nothing is read before it.
@MainActor
@Observable
final class ItemListViewModel {
    /// The business models, as the store hands them out: the row needs nothing else. `nil` until the stream's first
    /// value: the screen draws nothing for that frame.
    private(set) var items: [Item]?

    /// Shown once by the screen (a delete that failed to save).
    var notice: DSToastMessage?

    @ObservationIgnored private let store: ReferenceAppStore

    /// Reads nothing: SwiftUI builds the view model again on every render of the parent and throws the new one away,
    /// and a read here would run each time, inside the parent's body (which would then observe the rows).
    init(store: ReferenceAppStore) {
        self.store = store
    }

    /// The screen's `.task`: the rows now, and again after every change, until the screen leaves (the task is cancelled). With
    /// a local database there is nothing to fetch first; a network subject asks its repository's idempotent load here.
    func observe() async {
        // The read holds the store, never this view model, so the view model goes when the screen does.
        for await items in store.values(of: .items, { [store] in store.items() }) {
            self.items = items
        }
    }

    func delete(_ id: UUID) {
        if !store.deleteItem(id: id) {
            notice = .saveFailed
        }
        // The swipe expects the row gone in this frame; the stream would bring it a turn later.
        items = store.items()
    }
}
