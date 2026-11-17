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
    /// preview container (in memory, no telemetry: the tests build their own doubles), and `--seed` fills the store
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
            SampleData.seedIfEmpty(container.store)
        }
        #endif

        return .ready(container)
    }
}
