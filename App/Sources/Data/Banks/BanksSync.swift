import CoreKitNetwork
import CoreKitSync
import Foundation

/// The banks' side of the sync (the "offline-first" way of a subject): the list lives in the database, so it works
/// without a connection and survives closing the app, and the server feeds it. The rules are CoreKit's `SyncEngine`;
/// this file says where the data comes from and how it is written.
///
/// The banks only read: every pull is the whole list (`.fullList`, no cursor). A subject the user writes would also
/// implement `push(_:)` (the default refuses), and its store writes would queue a `PendingChange` in the same save as
/// the record (`ReferenceAppStore.queue(_:)`), then call the engine's `pushPending()`.
@MainActor
final class BanksSync: SyncSubject {
    static let subject = "banks"

    let name = BanksSync.subject

    private let store: ReferenceAppStore

    private let network: any NetworkServing

    init(store: ReferenceAppStore, network: any NetworkServing) {
        self.store = store
        self.network = network
    }

    var state: SyncState {
        store.syncState(subject: name)
    }

    func pull(since cursor: String?) async throws -> PullBatch<BankDTO> {
        let banks = try await network.request(path: BrasilAPI.banks, responseType: [BankDTO].self)

        return PullBatch(records: banks.filter { !$0.ispb.isEmpty }, cursor: nil, shape: .fullList)
    }

    func apply(_ batch: PullBatch<BankDTO>, keeping: Set<String>, state: SyncState) throws {
        guard store.applyBanks(batch, keeping: keeping, state: state, subject: name) else { throw SaveFailed() }
    }

    func resetState() throws {
        guard store.deleteBanks(subject: name) else { throw SaveFailed() }
    }
}

/// A bank as the server sends it.
struct BankDTO: Decodable, Sendable, SyncedRecord {
    let ispb: String

    let code: Int?

    let name: String

    let fullName: String?

    var entityID: String { ispb }
}
