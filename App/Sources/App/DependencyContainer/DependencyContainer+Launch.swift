import CoreKitPersistence
import Foundation
import Observation
import SwiftData

/// Where the launch is: opening the store, running on a container, or only the recovery screen.
enum AppLaunch {
    case opening
    case ready(DependencyContainer)
    case degraded
}

/// The launch, from the App's `init` to a container (decision 31). The store opens off the main thread, once per process
/// (SwiftData traps on a second container for the same models): a slow migration shows "Preparando seus dados…"
/// instead of a launch the system kills before the recovery screen could ever show. What has to happen before the app
/// finishes launching stays synchronous in `start`: the analytics (a crash during the migration must reach Crashlytics)
/// and the background registration, whose run waits for the container.
@MainActor
@Observable
final class AppLauncher {
    private(set) var state: AppLaunch

    /// A deep link that arrived while the store was opening: the tabs take it once they show.
    @ObservationIgnored private var heldURL: URL?

    @ObservationIgnored private var opening: Task<Void, Never>?

    @ObservationIgnored private var waiting: [CheckedContinuation<DependencyContainer?, Never>] = []

    init(state: AppLaunch) {
        self.state = state
    }

    /// The app's launch. In debug builds, `--uitests` and the app hosting the unit tests start ready on the preview
    /// container (in memory, nothing to wait for).
    static func start(options: LaunchOptions = DependencyContainer.launchOptions) -> AppLauncher {
        #if DEBUG
        if options.uiTests || options.isHostingTests {
            return AppLauncher(state: .ready(.preview(seeded: options.seed)))
        }
        #endif

        let settings = AppSettings(defaults: .standard)
        DependencyContainer.startAnalytics(settings: settings)

        let launcher = AppLauncher(state: .opening)
        DependencyContainer.registerBackgroundSync { await launcher.container() }

        launcher.open {
            #if DEBUG
            if options.slowStoreOpen {
                try? await Task.sleep(for: .seconds(3))
            }
            #endif

            return StoreFactory.open(forceDegraded: options.forceDegradedStore)
        } build: { modelContainer in
            let container = DependencyContainer.live(modelContainer: modelContainer, settings: settings, options: options)

            #if DEBUG
            if options.seed {
                container.seedSamples()
            }
            #endif

            return container
        }

        return launcher
    }

    /// Opens the store with `opening`, off the main thread, and builds the container on it. Only the first call opens.
    func open(
        _ opening: @escaping @Sendable () async -> StoreOpening,
        build: @escaping @MainActor (ModelContainer) -> DependencyContainer
    ) {
        guard self.opening == nil, case .opening = state else { return }

        self.opening = Task {
            switch await Task.detached(operation: opening).value {
            case .healthy(let modelContainer):
                finish(.ready(build(modelContainer)))

            case .degraded:
                finish(.degraded)
            }
        }
    }

    /// The container once the store opened, nil when it didn't; while it opens, waits (a background run that woke the
    /// app before the store was ready).
    func container() async -> DependencyContainer? {
        switch state {
        case .ready(let container):
            container

        case .degraded:
            nil

        case .opening:
            await withCheckedContinuation { waiting.append($0) }
        }
    }

    func hold(_ url: URL) {
        heldURL = url
    }

    /// The held deep link, handed once.
    func takeHeldURL() -> URL? {
        defer { heldURL = nil }
        return heldURL
    }

    private func finish(_ state: AppLaunch) {
        self.state = state

        let container: DependencyContainer? = if case .ready(let container) = state { container } else { nil }

        waiting.forEach { $0.resume(returning: container) }
        waiting = []
    }
}

extension DependencyContainer {
    /// The one read of the process's launch arguments; everything else receives the values.
    nonisolated static let launchOptions = LaunchOptions(
        arguments: ProcessInfo.processInfo.arguments,
        environment: ProcessInfo.processInfo.environment
    )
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
    /// `--slow-store-open` (Debug): the store takes 3 s to open, so "Preparando seus dados…" can be seen.
    var slowStoreOpen = false
    /// The app is hosting the unit tests (`XCTestConfigurationFilePath`): the preview container, no analytics.
    var isHostingTests = false

    init(
        uiTests: Bool = false,
        seed: Bool = false,
        forceDegradedStore: Bool = false,
        offline: Bool = false,
        slowStoreOpen: Bool = false,
        isHostingTests: Bool = false
    ) {
        self.uiTests = uiTests
        self.seed = seed
        self.forceDegradedStore = forceDegradedStore
        self.offline = offline
        self.slowStoreOpen = slowStoreOpen
        self.isHostingTests = isHostingTests
    }

    init(arguments: [String], environment: [String: String]) {
        #if DEBUG
        self.init(
            uiTests: arguments.contains("--uitests"),
            seed: arguments.contains("--seed"),
            forceDegradedStore: arguments.contains("--force-degraded-store"),
            offline: arguments.contains("--offline"),
            slowStoreOpen: arguments.contains("--slow-store-open"),
            isHostingTests: environment["XCTestConfigurationFilePath"] != nil
        )
        #else
        self.init()
        #endif
    }
}
