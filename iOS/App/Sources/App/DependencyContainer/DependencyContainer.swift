import CoreKit
import CoreKitAnalytics
import CoreKitNetwork
import CoreKitSync
import Foundation
import SwiftData

/// Composition root: one container for the whole app. It is born from a few roots (the store, the settings, the analytics
/// and the network) and is the only place that builds them and what hangs on them (the repositories, the sync engine). `live(modelContainer:settings:options:)` is the app's
/// (`DependencyContainer+Live.swift`); `preview()` is the same class over an in-memory store, for previews, `--uitests`
/// and the app hosting the unit tests (`DependencyContainer+Preview.swift`). Which of the two runs on each launch is
/// decided in `DependencyContainer+Launch.swift`, the only place that reads the process's launch arguments.
///
/// `Destination.resolve` (`Navigation/`) receives the container and hand each view model, through its `init`, only
/// what it uses: screens, stores and services never see the container (the architecture test keeps it in `App/` and
/// `Navigation/`).
@MainActor
final class DependencyContainer {
    // MARK: - Roots

    let store: ReferenceAppStore
    let settings: AppSettings
    let analytics: any AnalyticsClient

    // MARK: - Subjects

    /// Every cache of server data in memory. This app has no account; one with an account empties them all (and calls
    /// the sync engines' `reset()`) when the session ends.
    let sessionCaches = SessionCaches()

    /// Online: the holidays, in memory per year.
    let holidays: HolidaysRepository

    /// Offline-first: the banks, in the database, fed by the sync engine.
    let banks: BanksRepository
    let banksSync: SyncEngine<BanksSync, ServerFailure>

    /// Kept alive with the store's context.
    private let modelContainer: ModelContainer

    /// Only `live(modelContainer:settings:options:)` and `preview()` call it. It wires the roots and starts nothing.
    init(modelContainer: ModelContainer, settings: AppSettings, analytics: any AnalyticsClient, network: any NetworkServing) {
        self.modelContainer = modelContainer
        self.settings = settings
        self.analytics = analytics
        store = ReferenceAppStore(context: modelContainer.mainContext, analytics: analytics)
        holidays = sessionCaches.keep(HolidaysRepository(network: network))
        banksSync = SyncEngine(subject: BanksSync(store: store, network: network), outbox: store, mapError: ServerFailure.map)
        banks = BanksRepository(store: store, engine: banksSync)
    }
}
