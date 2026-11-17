import Foundation

extension DependencyContainer {
    /// The app's container, on the store file. Nil when the store didn't open: the root shows the recovery screen and
    /// nothing is created in its place (CoreKit never deletes the file).
    static func live(options: LaunchOptions) -> DependencyContainer? {
        let settings = AppSettings(defaults: .standard)
        let telemetry = FirebaseTelemetry(enabled: settings.telemetryEnabled, isAllowed: true)

        switch StoreFactory.open(forceDegraded: options.forceDegradedStore) {
        case .healthy(let modelContainer):
            return DependencyContainer(modelContainer: modelContainer, settings: settings, clock: AppClock(), telemetry: telemetry)

        case .degraded:
            return nil
        }
    }
}
