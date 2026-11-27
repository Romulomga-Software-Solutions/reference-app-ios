import CoreKitAnalytics
import CoreKitPersistence
import CoreKitTesting
import Foundation
import SwiftData
import Testing
@testable import ReferenceApp

/// `AppLauncher` (`App/DependencyContainer/DependencyContainer+Launch.swift`): the store opens off the App's `init`,
/// once per process, and what arrives meanwhile (a deep link, a background run) waits for it.
@MainActor
struct AppLauncherTests {
    private struct Failed: Error {}

    /// How many times the store was opened.
    private final class Openings: @unchecked Sendable {
        // Written from the opening's detached task and read after it ended (`eventually` on the launcher's state).
        private let lock = NSLock()
        private var value = 0

        var count: Int { lock.withLock { value } }

        func add() { lock.withLock { value += 1 } }
    }

    private static func build(_ modelContainer: ModelContainer) -> DependencyContainer {
        DependencyContainer(modelContainer: modelContainer, settings: AppSettings(defaults: UserDefaults(suiteName: "AppLauncherTests") ?? .standard), analytics: NoopAnalyticsClient(), network: NetworkServingMock())
    }

    private static func isReady(_ launcher: AppLauncher) -> Bool {
        if case .ready = launcher.state { true } else { false }
    }

    private static func isDegraded(_ launcher: AppLauncher) -> Bool {
        if case .degraded = launcher.state { true } else { false }
    }

    @Test func anOpenStoreMakesTheAppReady() async {
        let launcher = AppLauncher(state: .opening)

        launcher.open({ .healthy(StoreFactory.inMemory()) }, build: Self.build)

        #expect(await eventually { Self.isReady(launcher) })
    }

    @Test func aStoreThatDidNotOpenShowsTheRecoveryScreen() async {
        let launcher = AppLauncher(state: .opening)

        launcher.open({ .degraded(Failed()) }, build: Self.build)

        #expect(await eventually { Self.isDegraded(launcher) })
    }

    /// SwiftData traps on a second container for the same models: a second call never opens again.
    @Test func theStoreOpensOncePerProcess() async {
        let launcher = AppLauncher(state: .opening)
        let openings = Openings()

        launcher.open({ openings.add(); return .healthy(StoreFactory.inMemory()) }, build: Self.build)
        launcher.open({ openings.add(); return .healthy(StoreFactory.inMemory()) }, build: Self.build)

        #expect(await eventually { Self.isReady(launcher) })
        #expect(openings.count == 1)
    }

    /// A background run that woke the app before the store opened waits for it; one after a store that didn't open
    /// gets nothing.
    @Test func whoAsksForTheContainerWaitsForTheStore() async {
        let launcher = AppLauncher(state: .opening)
        let asking = Task { await launcher.container() != nil }

        launcher.open({ .healthy(StoreFactory.inMemory()) }, build: Self.build)

        #expect(await asking.value)

        let degraded = AppLauncher(state: .opening)
        let askingDegraded = Task { await degraded.container() }
        degraded.open({ .degraded(Failed()) }, build: Self.build)

        #expect(await askingDegraded.value == nil)
    }

    @Test func aLinkThatArrivedWhileOpeningIsHandedOnce() throws {
        let launcher = AppLauncher(state: .opening)
        let url = try #require(URL(string: "referenceapp://item/new"))

        launcher.hold(url)

        #expect(launcher.takeHeldURL() == url)
        #expect(launcher.takeHeldURL() == nil)
    }
}
