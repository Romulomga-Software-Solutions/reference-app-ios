import Foundation

/// How the launch went: with the store open, the app runs on a container; without it, only the recovery screen.
enum AppLaunch {
    case ready(DependencyContainer)
    case degraded
}

extension DependencyContainer {
    /// The one read of the process's launch arguments; everything else receives the values.
    nonisolated static let launchOptions = LaunchOptions(
        arguments: ProcessInfo.processInfo.arguments,
        environment: ProcessInfo.processInfo.environment
    )

    /// Picks the container for this launch. In debug builds, `--uitests` and the app hosting the unit tests run on the
    /// preview container (in memory, no analytics: the tests build their own doubles), and `--seed` fills the store
    /// with fictitious data.
    static func makeForLaunch(options: LaunchOptions = launchOptions) -> AppLaunch {
        #if DEBUG
        if options.uiTests || options.isHostingTests {
            return .ready(.preview(seeded: options.seed))
        }
        #endif

        guard let container = live(options: options) else { return .degraded }

        #if DEBUG
        if options.seed {
            container.seedSamples()
        }
        #endif

        return .ready(container)
    }
}

/// The launch arguments the app reacts to. The process is read once, in the composition root
/// (`DependencyContainer.launchOptions`), and each value reaches whoever needs it as a parameter: no screen, store or
/// service reads `ProcessInfo` on its own. The debug-only ones do nothing in a store build.
struct LaunchOptions: Equatable, Sendable {
    /// `--uitests` (Debug): clean in-memory store, clean settings, no analytics.
    var uiTests = false
    /// `--seed` (Debug): fills the store with fictitious data.
    var seed = false
    /// `--force-degraded-store` (Debug): shows the store's recovery screen.
    var forceDegradedStore = false
    /// `--offline` (Debug): the app sees no network (the simulator has no airplane mode to switch from the command line).
    var offline = false
    /// The app is hosting the unit tests (`XCTestConfigurationFilePath`): the preview container, no analytics.
    var isHostingTests = false

    init(uiTests: Bool = false, seed: Bool = false, forceDegradedStore: Bool = false, offline: Bool = false, isHostingTests: Bool = false) {
        self.uiTests = uiTests
        self.seed = seed
        self.forceDegradedStore = forceDegradedStore
        self.offline = offline
        self.isHostingTests = isHostingTests
    }

    init(arguments: [String], environment: [String: String]) {
        #if DEBUG
        self.init(
            uiTests: arguments.contains("--uitests"),
            seed: arguments.contains("--seed"),
            forceDegradedStore: arguments.contains("--force-degraded-store"),
            offline: arguments.contains("--offline"),
            isHostingTests: environment["XCTestConfigurationFilePath"] != nil
        )
        #else
        self.init()
        #endif
    }
}
