import CoreKitFirebase
import CoreKitNavigation
import CoreKitNetwork
import CoreKitSync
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

    /// The banks' sync beyond the screen: again whenever the network comes back, and in the background as an extra
    /// (needs `UIBackgroundModes` `fetch` and the identifier in `Info.plist`; without them nothing registers). Opening
    /// the screen and pulling it are the screen's.
    private func startSync(connectivity: AsyncStream<Bool>) {
        let engine = banksSync

        Task { await engine.follow(connectivity: connectivity) }

        BackgroundSync.register(identifier: "com.romulomga.referenceapp.sync") {
            await engine.sync() == nil
        }
    }

    /// Every screen the user sees reaches the analytics by its route's name: the navigation already reports each
    /// visible route (tab, push, sheet), so no screen reports itself. `routeName` never carries data.
    static func reportScreens(to analytics: any AnalyticsClient) {
        NavigationDiagnostics.observe { route in analytics.screen(route) }
    }
}

/// The monitor's changes as a stream, for `SyncEngine.follow`. The monitor has one handler: this is its only reader.
private enum Connectivity {
    static func changes(of monitor: any NetworkMonitoring) -> AsyncStream<Bool> {
        let (stream, continuation) = AsyncStream.makeStream(of: Bool.self, bufferingPolicy: .bufferingNewest(1))

        continuation.yield(monitor.isConnected)
        (monitor as? NetworkMonitor)?.setOnStatusChange { isConnected, _ in continuation.yield(isConnected) }

        return stream
    }
}

/// `--offline`: no network, ever, for the requests and for the sync.
private struct OfflineMonitor: NetworkMonitoring {
    var isConnected: Bool { false }

    var connectionType: ConnectionType { .unknown }

    func start() {}

    func stop() {}

    func requireConnection() throws {
        throw NetworkMonitorError.notConnected
    }
}
