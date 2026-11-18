import CoreKitNetwork
import CoreKitSync
import Foundation

// The server's side of the composition root: what the online and offline-first subjects need beyond the container's
// `init`. An app without them deletes this file, the network root and the repositories in the container, and the
// `monitor`/`startSync` lines in `live(options:)`.

extension DependencyContainer {
    /// The banks' sync beyond the screen: again whenever the network comes back, and in the background as an extra
    /// (needs `UIBackgroundModes` `fetch` and the identifier in `Info.plist`; without them nothing registers). Opening
    /// the screen and pulling it are the screen's.
    func startSync(connectivity: AsyncStream<Bool>) {
        let engine = banksSync

        Task { await engine.follow(connectivity: connectivity) }

        BackgroundSync.register(identifier: "com.romulomga.referenceapp.sync") {
            await engine.sync() == nil
        }
    }
}

/// The monitor's changes as a stream, for `SyncEngine.follow`. The monitor has one handler: this is its only reader.
enum Connectivity {
    static func changes(of monitor: any NetworkMonitoring) -> AsyncStream<Bool> {
        let (stream, continuation) = AsyncStream.makeStream(of: Bool.self, bufferingPolicy: .bufferingNewest(1))

        continuation.yield(monitor.isConnected)
        (monitor as? NetworkMonitor)?.setOnStatusChange { isConnected, _ in continuation.yield(isConnected) }

        return stream
    }
}

/// `--offline`: no network, ever, for the requests and for the sync.
struct OfflineMonitor: NetworkMonitoring {
    var isConnected: Bool { false }

    var connectionType: ConnectionType { .unknown }

    func start() {}

    func stop() {}

    func requireConnection() throws {
        throw NetworkMonitorError.notConnected
    }
}
