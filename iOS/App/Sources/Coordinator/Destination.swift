import CoreKitNavigation
import SwiftUI

/// Root route enum, CoreKit's `NavigableDestination`. The tabs are root cases; each feature keeps its screens in its
/// own enum, with its builder, in `Navigation/<Feature>Navigation.swift`. Ids are UUIDs, never names: `routeName` may
/// reach the crash reporter.
enum Destination: NavigableDestination {
    // Tabs
    case items
    case settings

    case item(ItemDestination)

    var routeName: String {
        switch self {
        case .items: "items"
        case .settings: "settings"
        case .item(let item): item.routeName
        }
    }

    /// Every screen of the app, built from its route with what it needs. `NavigationHost` calls this (through
    /// `ScreenBuilder`) for the root of each tab and for every push and sheet.
    @MainActor
    @ViewBuilder
    static func resolve(_ destination: Destination, dependencies: DependencyContainer) -> some View {
        switch destination {
        case .items:
            ItemsFeatureBuilder.buildList(dependencies: dependencies)

        case .settings:
            SettingsFeatureBuilder.buildSettings(dependencies: dependencies)

        case .item(let item):
            ItemsFeatureBuilder.build(for: item, dependencies: dependencies)
        }
    }
}

typealias AppCoordinator = Coordinator<Destination>
