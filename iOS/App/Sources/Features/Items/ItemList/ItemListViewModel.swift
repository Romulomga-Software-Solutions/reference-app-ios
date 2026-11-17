import DSKit
import Foundation
import Observation

/// The list of items, read from the store: the current value for the first frame, then the store's values stream while
/// the screen is on.
@MainActor
@Observable
final class ItemListViewModel {
    /// One row, as a value: the View never holds the database object.
    struct Row: Equatable, Identifiable, Sendable {
        let id: UUID
        let title: String
        let note: String
    }

    private(set) var rows: [Row]

    /// Shown once by the screen (a delete that failed to save).
    var notice: DSToastMessage?

    @ObservationIgnored private let store: TesteAppStore

    /// No side effect (SwiftUI runs it on every render of the parent): reading the current value is not one, and it
    /// paints the first frame without a flash of the empty state.
    init(store: TesteAppStore) {
        self.store = store
        rows = Self.read(store)
    }

    /// The screen's `.task`: the rows again after every change, until the screen leaves (the task is cancelled). With
    /// a local database there is nothing to fetch first; a network subject asks its repository's idempotent load here.
    func observe() async {
        for await rows in store.values({ [store] in Self.read(store) }) {
            self.rows = rows
        }
    }

    func delete(_ id: UUID) {
        guard let item = store.item(id: id) else { return }
        if !store.delete(item) {
            notice = .saveFailed
        }
        // The swipe expects the row gone in this frame; the stream would bring it a turn later.
        rows = Self.read(store)
    }

    /// The models turned into values. Static, so the stream holds the store and never this view model.
    private static func read(_ store: TesteAppStore) -> [Row] {
        store.items().map { Row(id: $0.id, title: $0.title, note: $0.note) }
    }
}
