import CoreKitNavigation
import SwiftUI

/// Every route of the app, CoreKit's `NavigableDestination`, and every screen built from it: the one place that builds
/// view models. The tabs are cases too. Each route says which tab it lives in (`tab`), how it shows (`presentation`)
/// and which URL opens it (`init?(url:)`), so the `Navigator` takes a deep link to the right stack. Ids are UUIDs,
/// never names: `routeName` reaches the analytics and the crash reporter.
///
/// One flat enum while the app is small. When it grows past a few dozen routes, each feature gets its own route enum
/// with a `screen(_:)` in `Navigation/<Feature>Navigation.swift`, and this file keeps one case per feature
/// (see ARQUITETURA.md, Navegação).
enum Destination: DeepLinkDestination {
    // MARK: - Routes

    // Tabs
    case items
    case holidays
    case banks
    case settings

    // Items
    /// New (nil) or edited item.
    case itemEditor(itemID: UUID?)
    /// Picks another item to copy from (the editor's "Copiar de outro item"): hands the chosen `Item` back with
    /// `finish(with:)`. The item being edited is left out.
    case itemPicker(excluding: UUID?)

    // MARK: - Where and how

    /// The tab whose stack the route lives in.
    var tab: Destination? {
        switch self {
        case .items, .itemEditor, .itemPicker: .items
        case .holidays: .holidays
        case .banks: .banks
        case .settings: .settings
        }
    }

    /// How a route shows, in the app and from a deep link alike: the editor is a sheet.
    var presentation: NavigationType {
        switch self {
        case .itemEditor, .itemPicker: .sheet
        case .items, .holidays, .banks, .settings: .push
        }
    }

    /// `referenceapp://item/<id>` opens that item's editor; `referenceapp://item/new`, a new one. Anything else is no route.
    init?(url: URL) {
        guard url.scheme == "referenceapp", url.host() == "item" else { return nil }

        let id = url.lastPathComponent
        if id == "new" {
            self = .itemEditor(itemID: nil)
        } else if let uuid = UUID(uuidString: id) {
            self = .itemEditor(itemID: uuid)
        } else {
            return nil
        }
    }

    var routeName: String {
        switch self {
        case .items: "items"
        case .holidays: "holidays"
        case .banks: "banks"
        case .settings: "settings"
        case .itemEditor: "item_editor"
        case .itemPicker: "item_picker"
        }
    }

    // MARK: - Screens

    /// Every screen of the app, built from its route with what its view model uses. The root hands it to the tab shell
    /// as a closure, and each `NavigationHost` calls it for its tab's root and for every push and sheet.
    @MainActor
    @ViewBuilder
    static func resolve(_ destination: Destination, dependencies: DependencyContainer) -> some View {
        switch destination {
        case .items:
            ItemListView(viewModel: ItemListViewModel(store: dependencies.store))

        case .holidays:
            HolidaysView(viewModel: HolidaysViewModel(repository: dependencies.holidays, now: Date.init))

        case .banks:
            BanksView(viewModel: BanksViewModel(repository: dependencies.banks, now: Date.init))

        case .settings:
            SettingsView(viewModel: SettingsViewModel(settings: dependencies.settings, analytics: dependencies.analytics))

        case .itemEditor(let itemID):
            ItemEditorView(viewModel: ItemEditorViewModel(itemID: itemID, store: dependencies.store))

        case .itemPicker(let excluding):
            ItemPickerView(viewModel: ItemPickerViewModel(excluding: excluding, store: dependencies.store))
        }
    }

    /// The numbers on the tabs: the shell holds this view model and draws what it counts (see `MainTabView`).
    @MainActor
    static func tabBadges(dependencies: DependencyContainer) -> TabBadgesViewModel {
        TabBadgesViewModel(store: dependencies.store)
    }

    /// While the store opens (`AppLauncher`): no route, no container yet.
    @MainActor
    static func storeOpening() -> some View {
        StoreOpeningView(viewModel: StoreOpeningViewModel())
    }

    /// The store's recovery screen: the root shows it in place of the app when the store didn't open, so it is no
    /// route and has no container; its one dependency is the file check.
    @MainActor
    static func storeRecovery() -> some View {
        StoreRecoveryView(viewModel: StoreRecoveryViewModel(isReachable: StoreFactory.isReachable))
    }
}

typealias AppCoordinator = Coordinator<Destination>
