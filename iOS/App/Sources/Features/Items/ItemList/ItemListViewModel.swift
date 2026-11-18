import DSKit
import Foundation
import Observation

/// The list of items, read from the store: the current value for the first frame, then the store's values stream while
/// the screen is on.
@MainActor
@Observable
final class ItemListViewModel {
    /// The business models, as the store hands them out: the row needs nothing else.
    private(set) var items: [Item]

    /// Shown once by the screen (a delete that failed to save).
    var notice: DSToastMessage?

    @ObservationIgnored private let store: ReferenceAppStore

    /// No side effect (SwiftUI runs it on every render of the parent): reading the current value is not one, and it
    /// paints the first frame without a flash of the empty state.
    init(store: ReferenceAppStore) {
        self.store = store
        items = store.items()
    }

    /// The screen's `.task`: the rows again after every change, until the screen leaves (the task is cancelled). With
    /// a local database there is nothing to fetch first; a network subject asks its repository's idempotent load here.
    func observe() async {
        // The read holds the store, never this view model, so the view model goes when the screen does.
        for await items in store.values({ [store] in store.items() }) {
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
