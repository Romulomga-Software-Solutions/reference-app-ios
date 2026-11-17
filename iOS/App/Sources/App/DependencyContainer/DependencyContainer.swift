import Foundation
import SwiftData

/// Composition root: one container for the whole app. It is born from a few roots (the store, the settings, the clock
/// and the telemetry) and is the only place that builds them. `live(options:)` is the app's
/// (`DependencyContainer+Live.swift`); `preview()` is the same class over an in-memory store, for previews, `--uitests`
/// and the app hosting the unit tests (`DependencyContainer+Preview.swift`). Which of the two runs on each launch is
/// decided in `DependencyContainer+Launch.swift`, the only place that reads the process's launch arguments.
///
/// The builders in `Coordinator/Navigation/` receive the container and hand each view model, through its `init`, only
/// what it uses: screens, stores and services never see the container (the architecture test keeps it in `App/` and
/// `Coordinator/`).
@MainActor
final class DependencyContainer {
    // MARK: - Roots

    let store: TesteAppStore
    let settings: AppSettings
    let clock: AppClock
    let telemetry: any TelemetryLogging

    // MARK: - Built on the roots

    let screenTracker: ScreenTracker

    /// Kept alive with the store's context.
    private let modelContainer: ModelContainer

    /// Only `live(options:)` and `preview()` call it. It wires the roots and starts nothing.
    init(modelContainer: ModelContainer, settings: AppSettings, clock: AppClock, telemetry: any TelemetryLogging) {
        self.modelContainer = modelContainer
        self.settings = settings
        self.clock = clock
        self.telemetry = telemetry
        store = TesteAppStore(context: modelContainer.mainContext, telemetry: telemetry)
        screenTracker = ScreenTracker { [telemetry] in telemetry.screen($0) }
    }
}
