import CoreKitNavigation
import SwiftUI

/// Root route enum, CoreKit's `NavigableDestination`. The tabs are root cases; each feature keeps its screens in its
/// own enum, with its builder, in `Navigation/<Feature>Navigation.swift`. Ids are UUIDs, never names: `routeName` may
/// reach the crash reporter. Each route says which tab it lives in (`tab`) and which URL opens it (`init?(url:)`), so
/// the `Navigator` takes a deep link to the right stack.
enum Destination: DeepLinkDestination {
    // Tabs
    case items
    case settings

    case item(ItemDestination)

    /// The tab whose stack the route lives in.
    var tab: Destination? {
        switch self {
        case .items, .item: .items
        case .settings: .settings
        }
    }

    /// How a route shows, in the app and from a deep link alike: the editor is a sheet.
    var presentation: NavigationType {
        switch self {
        case .item(.editor): .sheet
        case .items, .settings: .push
        }
    }

    /// `testeapp://item/<id>` opens that item's editor; `testeapp://item/new`, a new one. Anything else is no route.
    init?(url: URL) {
        guard url.scheme == "testeapp", url.host() == "item" else { return nil }

        let id = url.lastPathComponent
        if id == "new" {
            self = .item(.editor(itemID: nil))
        } else if let uuid = UUID(uuidString: id) {
            self = .item(.editor(itemID: uuid))
        } else {
            return nil
        }
    }

    var routeName: String {
        switch self {
        case .items: "items"
        case .settings: "settings"
        case .item(let item): item.routeName
        }
    }

    /// Every screen of the app, built from its route with what it needs. The root hands it to the tab shell as a
    /// closure, and each `NavigationHost` calls it for its tab's root and for every push and sheet.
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
