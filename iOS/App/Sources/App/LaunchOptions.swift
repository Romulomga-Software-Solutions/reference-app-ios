import Foundation

/// The launch arguments the app reacts to. The process is read once, in the composition root
/// (`DependencyContainer.launchOptions`), and each value reaches whoever needs it as a parameter: no screen, store or
/// service reads `ProcessInfo` on its own. The debug-only ones do nothing in a store build.
struct LaunchOptions: Equatable, Sendable {
    /// `--uitests` (Debug): clean in-memory store, clean settings, no telemetry.
    var uiTests = false
    /// `--seed` (Debug): fills the store with fictitious data.
    var seed = false
    /// `--force-degraded-store` (Debug): shows the store's recovery screen.
    var forceDegradedStore = false
    /// The app is hosting the unit tests (`XCTestConfigurationFilePath`): the preview container, no telemetry.
    var isHostingTests = false

    init(uiTests: Bool = false, seed: Bool = false, forceDegradedStore: Bool = false, isHostingTests: Bool = false) {
        self.uiTests = uiTests
        self.seed = seed
        self.forceDegradedStore = forceDegradedStore
        self.isHostingTests = isHostingTests
    }

    init(arguments: [String], environment: [String: String]) {
        #if DEBUG
        self.init(
            uiTests: arguments.contains("--uitests"),
            seed: arguments.contains("--seed"),
            forceDegradedStore: arguments.contains("--force-degraded-store"),
            isHostingTests: environment["XCTestConfigurationFilePath"] != nil
        )
        #else
        self.init()
        #endif
    }
}
