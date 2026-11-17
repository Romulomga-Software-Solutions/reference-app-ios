import CoreKitAnalytics
import Foundation

#if DEBUG
extension DependencyContainer {
    /// The container of previews, `--uitests` and the app hosting the unit tests: the same class as the app's, with the
    /// real store over an in-memory database, settings in a clean suite and analytics that send nothing.
    static func preview(seeded: Bool = false) -> DependencyContainer {
        let name = "preview"
        UserDefaults().removePersistentDomain(forName: name)
        let settings = AppSettings(defaults: UserDefaults(suiteName: name) ?? .standard)

        let container = DependencyContainer(
            modelContainer: StoreFactory.inMemory(),
            settings: settings,
            analytics: NoopAnalyticsClient()
        )

        if seeded {
            container.seedSamples()
        }

        return container
    }

    /// Fictitious data for `--seed` and the previews: never a real person's data. Only into an empty store.
    func seedSamples() {
        guard store.items().isEmpty else { return }

        store.createItem(title: "Exemplo de item", note: "Criado pelo --seed")
        store.createItem(title: "Outro exemplo", note: "")
    }
}
#endif
