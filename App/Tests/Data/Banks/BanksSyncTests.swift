import CoreKitSync
import Foundation
@testable import ReferenceApp
import Testing

/// What is the banks' own: the full list written with its state in one save (inserted, updated, removed, the records
/// with a change waiting kept), a failed save writing nothing, and the end of the session. Order, retries, one run at a
/// time and what a pull may touch are `SyncEngine`'s, tested in CoreKit.
@MainActor
struct BanksSyncTests {
    private let store = ReferenceAppStoreMock()
    private let network = NetworkServingMock()

    private func batch(_ banks: [BankDTO]) -> PullBatch<BankDTO> {
        PullBatch(records: banks, cursor: nil, shape: .fullList)
    }

    private func bank(_ ispb: String, _ name: String, code: Int? = nil) -> BankDTO {
        BankDTO(ispb: ispb, code: code, name: name, fullName: nil)
    }

    @Test func aFullListInsertsUpdatesAndRemovesInOneSave() throws {
        let sync = BanksSync(store: store, network: network)
        let syncedAt = Date(timeIntervalSince1970: 1_000)
        try sync.apply(batch([bank("1", "Um", code: 1), bank("2", "Dois", code: 2)]), keeping: [], state: SyncState(syncedAt: syncedAt))
        let saves = store.saveCount

        try sync.apply(batch([bank("2", "Dois novo", code: 2), bank("3", "Três", code: 3)]), keeping: [], state: SyncState(syncedAt: syncedAt.addingTimeInterval(60)))

        #expect(store.banks().map(\.name) == ["Dois novo", "Três"])
        #expect(store.banks().first?.fullName == "Dois novo", "no full name: the name")
        #expect(store.saveCount == saves + 1, "the data and the state in one save")
        #expect(sync.state.syncedAt == syncedAt.addingTimeInterval(60))
    }

    @Test func aRecordWithAChangeWaitingStays() throws {
        let sync = BanksSync(store: store, network: network)
        try sync.apply(batch([bank("1", "Um"), bank("2", "Dois")]), keeping: [], state: SyncState())

        try sync.apply(batch([bank("2", "Dois")]), keeping: ["1"], state: SyncState())

        #expect(store.banks().map(\.id).sorted() == ["1", "2"])
    }

    /// The cursor never moves without the data: a save that fails leaves both as they were.
    @Test func aFailedSaveWritesNeitherTheDataNorTheState() throws {
        let sync = BanksSync(store: store, network: network)
        store.failsSave = true

        #expect(throws: SaveFailed.self) {
            try sync.apply(batch([bank("1", "Um")]), keeping: [], state: SyncState(syncedAt: .now))
        }

        #expect(store.banks().isEmpty)
        #expect(sync.state == SyncState())
    }

    @Test func aPullReadsTheWholeListAndSkipsRowsWithoutAnID() async throws {
        network.answer(BrasilAPI.banks, with: """
            [{"ispb":"00000000","name":"BCO DO BRASIL S.A.","code":1,"fullName":"Banco do Brasil S.A.","cnpj":null},
             {"ispb":"","name":"Sem ISPB","code":null,"fullName":null}]
            """)
        let sync = BanksSync(store: store, network: network)

        let pulled = try await sync.pull(since: nil)

        #expect(pulled.records.map(\.ispb) == ["00000000"])
        #expect(pulled.shape == .fullList)
    }

    @Test func theEndOfTheSessionTakesTheBanksAndTheState() throws {
        let sync = BanksSync(store: store, network: network)
        try sync.apply(batch([bank("1", "Um")]), keeping: [], state: SyncState(syncedAt: .now))

        try sync.resetState()

        #expect(store.banks().isEmpty)
        #expect(sync.state == SyncState())
    }
}
