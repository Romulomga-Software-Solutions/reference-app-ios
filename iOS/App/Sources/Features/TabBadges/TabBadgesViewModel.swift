import Foundation
import Observation

/// The numbers on the tabs. The shell (`MainTabView`) only draws them: what a tab counts is a rule, and rules are a view
/// model's, tested here. The example counts the items; a real app counts what asks for attention (what is due today,
/// what is late), and zero shows no badge.
@MainActor
@Observable
final class TabBadgesViewModel {
    /// The Itens tab's number; 0 until the stream's first value, which the tab shows as no badge.
    private(set) var items = 0

    @ObservationIgnored private let store: ReferenceAppStore

    /// Reads nothing, like every view model: the stream does, while the tabs are on screen.
    init(store: ReferenceAppStore) {
        self.store = store
    }

    /// The shell's `.task`: follows only the subjects the badges count.
    func observe() async {
        for await count in store.values(of: .items, { [store] in store.items().count }) {
            items = count
        }
    }
}
