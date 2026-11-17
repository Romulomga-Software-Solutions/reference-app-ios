import CoreKitNavigation
import DSKit
import SwiftUI

/// The tab shell. The `Navigator` owns every tab's stack (created the first time a tab shows) and the selection;
/// each `NavigationTab` draws its tab's stack and asks `screen` (the root's `Destination.resolve`, which holds the
/// container this view never sees) for every route. A deep link goes through the navigator, which picks the tab.
struct MainTabView<Screen: View>: View {
    /// The screen of any route.
    let screen: (Destination) -> Screen

    @State private var navigator = Navigator<Destination>(tab: .items)

    var body: some View {
        TabNavigationRoot(navigator) {
            NavigationTab(.items, screen: screen) {
                Label("Itens", systemImage: Symbol.itemsTab)
            }
            .accessibilityIdentifier(A11yID.tabItems)

            NavigationTab(.settings, screen: screen) {
                Label("Ajustes", systemImage: Symbol.settingsTab)
            }
            .accessibilityIdentifier(A11yID.tabSettings)
        }
        .onOpenURL { navigator.open($0) }
    }
}
