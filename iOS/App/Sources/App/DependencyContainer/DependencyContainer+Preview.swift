import Foundation

#if DEBUG
extension DependencyContainer {
    /// The container of previews, `--uitests` and the app hosting the unit tests: the same class as the app's, with the
    /// real store over an in-memory database, settings in a clean suite and a telemetry that never turns on.
    static func preview(seeded: Bool = false) -> DependencyContainer {
        let name = "preview"
        UserDefaults().removePersistentDomain(forName: name)
        let settings = AppSettings(defaults: UserDefaults(suiteName: name) ?? .standard)

        let container = DependencyContainer(
            modelContainer: StoreFactory.inMemory(),
            settings: settings,
            clock: AppClock(),
            telemetry: FirebaseTelemetry(enabled: false, isAllowed: false)
        )

        if seeded {
            SampleData.seedIfEmpty(container.store)
        }

        return container
    }
}
#endif
