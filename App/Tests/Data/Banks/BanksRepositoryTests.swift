import CoreKitSync
import CoreKitTesting
import Foundation
@testable import ReferenceApp
import Testing

/// The banks screen's rule of freshness: opening reads the server when the copy is a day old, or there is none.
@MainActor
struct BanksRepositoryTests {
    private let store = ReferenceAppStoreMock()
    private let network = NetworkServingMock()

    private func repository(now: Date) -> BanksRepository {
        let engine = SyncEngine(subject: BanksSync(store: store, network: network), outbox: store, mapError: ServerFailure.map, now: { now })
        return BanksRepository(store: store, engine: engine)
    }

    @Test func aCopyFromTodayIsLeftAloneAndOneADayOldIsReadAgain() async throws {
        network.answer(BrasilAPI.banks, with: "[]")
        let now = Date(timeIntervalSince1970: 1_000_000)
        store.setSyncState(SyncState(syncedAt: now.addingTimeInterval(-3_600)), subject: BanksSync.subject)
        try store.saveOrThrow()

        repository(now: now).syncIfStale()
        #expect(await holdsThroughout(timeout: .milliseconds(200)) { network.calls.isEmpty })

        repository(now: now.addingTimeInterval(TimeInterval(BanksRepository.maxAge.components.seconds))).syncIfStale()
        #expect(await eventually { network.calls == [BrasilAPI.banks] })
    }

    @Test func neverSyncedIsReadOnOpening() async {
        network.answer(BrasilAPI.banks, with: #"[{"ispb":"1","name":"Um","code":1,"fullName":null}]"#)
        let repository = repository(now: .now)

        repository.syncIfStale()

        #expect(await eventually { repository.banks(matching: "").map(\.name) == ["Um"] })
    }
}
