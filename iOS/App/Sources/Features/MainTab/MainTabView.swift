import CoreKitNavigation
import DSKit
import SwiftUI

/// The tab shell. It gets the `ScreenBuilder`, never the container: each tab's host builds its screens through it.
struct MainTabView: View {
    let screens: ScreenBuilder

    @State private var tabs = TabNavigation<Destination>(selection: .items)
    @State private var itemsCoordinator = AppCoordinator()
    @State private var settingsCoordinator = AppCoordinator()

    var body: some View {
        TabNavigationRoot(tabNavigation: tabs) {
            NavigationHost(.items, coordinator: itemsCoordinator, viewBuilder: screens.screen(for:))
                .tabItem { Label("Itens", systemImage: "tray.full.fill") }
                .tag(Destination.items)
                .accessibilityIdentifier(A11yID.tabItems)

            NavigationHost(.settings, coordinator: settingsCoordinator, viewBuilder: screens.screen(for:))
                .tabItem { Label("Ajustes", systemImage: "gearshape.fill") }
                .tag(Destination.settings)
                .accessibilityIdentifier(A11yID.tabSettings)
        }
    }
}
