import CoreKit
import CoreKitSync
import Foundation

/// What the banks screen reads and asks: the list from the database (the source of truth, even offline) and where the
/// sync stands, in one flow. The screen never sees the engine or the network.
@MainActor
final class BanksRepository {
    /// How old a copy may be before opening the screen reads the server again.
    static let maxAge: Duration = .seconds(24 * 3_600)

    private let store: ReferenceAppStore

    private let engine: SyncEngine<BanksSync, ServerFailure>

    init(store: ReferenceAppStore, engine: SyncEngine<BanksSync, ServerFailure>) {
        self.store = store
        self.engine = engine
    }

    var status: SyncStatus<ServerFailure> {
        engine.status
    }

    func banks(matching query: String) -> [Bank] {
        store.banks(matching: query)
    }

    /// What `read` makes of the banks and the sync now, and again after every save and every change of the sync.
    func values<Value: Sendable & Equatable>(_ read: @escaping @MainActor (BanksRepository) -> Value) -> AsyncStream<Value> {
        store.values(of: .banks) { [self] in
            _ = engine.status
            return read(self)
        }
    }

    /// Opening the screen: a copy older than a day (or none) is read again. The run is the engine's: leaving the screen
    /// never cancels it.
    func syncIfStale() {
        Task { await engine.syncIfStale(maxAge: Self.maxAge) }
    }

    /// Pull to refresh and "Tentar de novo"; the failure is for a toast.
    func refresh() async -> ServerFailure? {
        await engine.sync()
    }
}
