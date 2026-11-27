import CoreKitNavigation
import DSKit
import SwiftUI

/// The tab shell: navigation, not a screen (no rules, no data of its own). The `Navigator` owns every tab's stack
/// (created the first time a tab shows) and the selection; each `NavigationTab` draws its tab's stack and asks
/// `Destination.resolve` for every route. A deep link goes through the navigator, which picks the tab. It lives in
/// `Navigation/` with `Destination`, so it may hold the container. The numbers on the tabs are
/// `TabBadgesViewModel`'s, built by `Destination.tabBadges`: the shell only draws them.
struct MainTabView: View {
    let dependencies: DependencyContainer

    /// The deep link that arrived while the store was opening, if any: opened once, when the tabs first show.
    let takeHeldURL: () -> URL?

    @State private var navigator = Navigator<Destination>(tab: .items)

    @State private var badges: TabBadgesViewModel

    init(dependencies: DependencyContainer, takeHeldURL: @escaping () -> URL? = { nil }) {
        self.dependencies = dependencies
        self.takeHeldURL = takeHeldURL
        _badges = State(initialValue: Destination.tabBadges(dependencies: dependencies))
    }

    var body: some View {
        TabNavigationRoot(navigator) {
            NavigationTab(.items, screen: screen) {
                Label("Itens", systemImage: Symbol.itemsTab)
            }
            .badge(badges.items)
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
        .task { await badges.observe() }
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
