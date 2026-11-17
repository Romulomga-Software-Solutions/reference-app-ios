import CoreKitNavigation
import DSKit
import SwiftUI

/// The tab shell. Three pieces make each tab navigate:
/// - `Destination.resolve`, handed in by the root as `screen`: the map from a route to its finished screen (the root
///   holds the container; this view never sees it);
/// - one `AppCoordinator` per tab: that stack's state (what is pushed, which sheet is open), owned here so a tab keeps
///   its own stack and code outside it (a deep link) can drive it;
/// - `NavigationHost`: the view that draws the `NavigationStack` from its coordinator and asks `screen` for every route.
struct MainTabView<Screen: View>: View {
    /// The screen of any route.
    let screen: (Destination) -> Screen

    @State private var tabs = TabNavigation<Destination>(selection: .items)
    @State private var itemsCoordinator = AppCoordinator()
    @State private var settingsCoordinator = AppCoordinator()

    var body: some View {
        TabNavigationRoot(tabNavigation: tabs) {
            NavigationHost(.items, coordinator: itemsCoordinator, viewBuilder: screen)
                .tabItem { Label("Itens", systemImage: "tray.full.fill") }
                .tag(Destination.items)
                .accessibilityIdentifier(A11yID.tabItems)

            NavigationHost(.settings, coordinator: settingsCoordinator, viewBuilder: screen)
                .tabItem { Label("Ajustes", systemImage: "gearshape.fill") }
                .tag(Destination.settings)
                .accessibilityIdentifier(A11yID.tabSettings)
        }
    }
}
