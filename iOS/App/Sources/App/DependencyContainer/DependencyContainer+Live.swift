import CoreKitFirebase
import CoreKitNavigation
import CoreKitNetwork
import Foundation

extension DependencyContainer {
    /// The app's container, on the store file. Nil when the store didn't open: the root shows the recovery screen and
    /// nothing is created in its place (CoreKit never deletes the file).
    static func live(options: LaunchOptions) -> DependencyContainer? {
        let settings = AppSettings(defaults: .standard)

        // The user's choice first: switched off, no engine is set up and nothing leaves the device. Then the engines
        // this app reports to (Firebase Analytics + Crashlytics; a Mixpanel would be `.mixpanel(token:)` here). Store
        // and TestFlight builds collect; debug only with `--analytics-debug`.
        Analytics.setCollectionEnabled(settings.analyticsEnabled)
        Analytics.start(engines: [.firebase()], policy: .storeBuildsOnly)
        reportScreens(to: Analytics.shared)

        switch StoreFactory.open(forceDegraded: options.forceDegradedStore) {
        case .healthy(let modelContainer):
            let monitor: any NetworkMonitoring = options.offline ? OfflineMonitor() : NetworkMonitor()
            monitor.start()

            let container = DependencyContainer(
                modelContainer: modelContainer,
                settings: settings,
                analytics: Analytics.shared,
                network: NetworkService(baseURL: BrasilAPI.baseURL, monitor: monitor)
            )

            container.startSync(connectivity: Connectivity.changes(of: monitor))

            return container

        case .degraded:
            return nil
        }
    }

    /// Every screen the user sees reaches the analytics by its route's name: the navigation already reports each
    /// visible route (tab, push, sheet), so no screen reports itself. `routeName` never carries data.
    static func reportScreens(to analytics: any AnalyticsClient) {
        NavigationDiagnostics.observe { route in analytics.screen(route) }
    }
}
