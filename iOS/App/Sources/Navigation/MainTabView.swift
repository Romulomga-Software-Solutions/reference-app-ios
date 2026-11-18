import CoreKitNavigation
import DSKit
import SwiftUI

/// The tab shell: navigation, not a screen (no view model, no rules). The `Navigator` owns every tab's stack (created
/// the first time a tab shows) and the selection; each `NavigationTab` draws its tab's stack and asks
/// `Destination.resolve` for every route. A deep link goes through the navigator, which picks the tab. It lives in
/// `Navigation/` with `Destination`, so it may hold the container.
struct MainTabView: View {
    let dependencies: DependencyContainer

    /// The deep link that arrived while the store was opening, if any: opened once, when the tabs first show.
    var takeHeldURL: () -> URL? = { nil }

    @State private var navigator = Navigator<Destination>(tab: .items)

    var body: some View {
        TabNavigationRoot(navigator) {
            NavigationTab(.items, screen: screen) {
                Label("Itens", systemImage: Symbol.itemsTab)
            }
            .accessibilityIdentifier(A11yID.tabItems)

            NavigationTab(.holidays, screen: screen) {
                Label("Feriados", systemImage: Symbol.holidaysTab)
            }
            .accessibilityIdentifier(A11yID.tabHolidays)

            NavigationTab(.banks, screen: screen) {
                Label("Bancos", systemImage: Symbol.banksTab)
            }
            .accessibilityIdentifier(A11yID.tabBanks)

            NavigationTab(.settings, screen: screen) {
                Label("Ajustes", systemImage: Symbol.settingsTab)
            }
            .accessibilityIdentifier(A11yID.tabSettings)
        }
        .onOpenURL { navigator.open($0) }
        .task {
            if let url = takeHeldURL() {
                navigator.open(url)
            }
        }
    }

    private func screen(_ destination: Destination) -> some View {
        Destination.resolve(destination, dependencies: dependencies)
    }
}
