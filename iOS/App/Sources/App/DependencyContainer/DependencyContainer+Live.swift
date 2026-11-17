import CoreKitNavigation
import Foundation

extension DependencyContainer {
    /// The app's container, on the store file. Nil when the store didn't open: the root shows the recovery screen and
    /// nothing is created in its place (CoreKit never deletes the file).
    static func live(options: LaunchOptions) -> DependencyContainer? {
        let settings = AppSettings(defaults: .standard)
        let telemetry = FirebaseTelemetry(enabled: settings.telemetryEnabled, isAllowed: true)
        reportScreens(to: telemetry)

        switch StoreFactory.open(forceDegraded: options.forceDegradedStore) {
        case .healthy(let modelContainer):
            return DependencyContainer(modelContainer: modelContainer, settings: settings, clock: AppClock(), telemetry: telemetry)

        case .degraded:
            return nil
        }
    }

    /// Every screen the user sees reaches the telemetry by its route's name: the navigation already reports each
    /// visible route (tab, push, sheet), so no screen reports itself. `routeName` never carries data.
    static func reportScreens(to telemetry: any TelemetryLogging) {
        NavigationDiagnostics.observe { route in telemetry.screen(route) }
    }
}
