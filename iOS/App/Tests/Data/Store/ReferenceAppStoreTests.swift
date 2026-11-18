import CoreKitSync
import CoreKitTesting
import Foundation
import Testing
@testable import ReferenceApp

/// `ReferenceAppStore` and its values stream (`Data/Store/`): the rules every feature relies on are tested here, once.
@MainActor
struct ReferenceAppStoreTests {
    private let store = ReferenceAppStoreMock()

    @Test func itemsComeNewestFirst() {
        store.createItem(title: "Primeiro", note: "")
        store.createItem(title: "Segundo", note: "")

        #expect(store.items().map(\.title) == ["Segundo", "Primeiro"])
    }

    @Test func aFailedSaveUndoesWhatWasHalfDoneAndRecordsIt() {
        store.failsSave = true

        #expect(store.createItem(title: "Comprar pão", note: "") == nil)
        #expect(store.items().isEmpty, "nothing half-made stays behind, so trying again doesn't duplicate it")
        #expect(store.recorded.errors.map(\.context) == ["save"])
    }

    @Test func aSaveMadeElsewhereReachesTheValuesStream() async {
        let latest = Latest()
        let reading = Task { [store] in
            for await titles in store.values({ store.items().map(\.title) }) {
                latest.titles = titles
            }
        }
        defer { reading.cancel() }
        #expect(await eventually { latest.titles == [] })

        store.createItem(title: "Criado em outra tela", note: "")

        #expect(await eventually { latest.titles == ["Criado em outra tela"] })
    }

    // MARK: - A screen's stream follows its subject

    /// Measured before the change (18/11, 300 banks, 50 items): each item created ran the banks read again, and a banks
    /// sync ran the items read. Now each stream reads again only after a save that wrote its subject.
    @Test func aSaveWakesOnlyTheStreamsOfWhatItWrote() async throws {
        let reads = Reads(store: store)
        defer { reads.stop() }
        #expect(await eventually { reads.items == 1 && reads.banks == 1 })

        let item = try #require(store.createItem(title: "Comprar pão", note: ""))
        #expect(await eventually { reads.items == 2 })

        store.applyBanks(Self.banks(["1"]), keeping: [], state: SyncState(), subject: "banks")
        #expect(await eventually { reads.banks == 2 })

        store.deleteItem(id: item.id)
        #expect(await eventually { reads.items == 3 })

        await settle()
        #expect(reads.items == 3, "the banks' save left the items alone")
        #expect(reads.banks == 2, "the items' saves left the banks alone")
    }

    /// Each subject lists every type it reads: inserting, changing and deleting each one wakes it, and a write of a type it
    /// doesn't list (the sync state, alone) does not.
    @Test func eachSubjectWakesOnEveryWriteOfItsTypes() async throws {
        let reads = Reads(store: store)
        defer { reads.stop() }
        #expect(await eventually { reads.items == 1 && reads.banks == 1 })

        let item = try #require(store.createItem(title: "Antes", note: ""))
        #expect(await eventually { reads.items == 2 })
        store.update(Item(id: item.id, title: "Depois", note: "", createdAt: item.createdAt))
        #expect(await eventually { reads.items == 3 })
        store.deleteItem(id: item.id)
        #expect(await eventually { reads.items == 4 })

        store.applyBanks(Self.banks(["1", "2"]), keeping: [], state: SyncState(), subject: "banks")
        #expect(await eventually { reads.banks == 2 })
        store.applyBanks(Self.banks(["1", "2"], name: "Outro"), keeping: [], state: SyncState(), subject: "banks")
        #expect(await eventually { reads.banks == 3 })
        store.applyBanks(Self.banks(["1"], name: "Outro"), keeping: [], state: SyncState(), subject: "banks")
        #expect(await eventually { reads.banks == 4 })

        store.setSyncState(SyncState(syncedAt: .now), subject: "banks")
        try store.saveOrThrow()
        await settle()
        #expect(reads.banks == 4)
        #expect(reads.items == 4)
    }

    /// A sync that brought nothing new writes nothing: the banks screen doesn't read again.
    @Test func aSyncWithNothingNewLeavesTheBanksScreenAlone() async {
        let reads = Reads(store: store)
        defer { reads.stop() }
        #expect(await eventually { reads.banks == 1 })
        store.applyBanks(Self.banks(["1", "2"]), keeping: [], state: SyncState(), subject: "banks")
        #expect(await eventually { reads.banks == 2 })

        store.applyBanks(Self.banks(["1", "2"]), keeping: [], state: SyncState(syncedAt: .now), subject: "banks")
        await settle()

        #expect(reads.banks == 2)
    }

    /// The default stream still follows every save, whatever it reads.
    @Test func theDefaultStreamFollowsEverySave() async {
        let reads = Reads(store: store)
        let reading = Task { [store, reads] in
            for await _ in store.values({ reads.other += 1; return 0 }) {}
        }
        defer {
            reading.cancel()
            reads.stop()
        }
        #expect(await eventually { reads.other == 1 })

        store.setSyncState(SyncState(syncedAt: .now), subject: "banks")
        store.save()

        #expect(await eventually { reads.other == 2 })
    }

    private static func banks(_ ids: [String], name: String = "Banco") -> PullBatch<BankDTO> {
        PullBatch(records: ids.map { BankDTO(ispb: $0, code: nil, name: "\(name) \($0)", fullName: nil) }, cursor: nil, shape: .fullList)
    }

    /// Enough turns for a stream that was going to read again to have done it.
    private func settle() async {
        for _ in 0..<50 {
            await Task.yield()
        }
    }
}

/// How many times each screen's read ran.
@MainActor
private final class Reads {
    var items = 0
    var banks = 0
    var other = 0
    private var tasks: [Task<Void, Never>] = []

    init(store: ReferenceAppStore) {
        tasks.append(Task { [weak self, store] in
            for await _ in store.values(of: .items, { self?.items += 1; return store.items() }) {}
        })
        tasks.append(Task { [weak self, store] in
            for await _ in store.values(of: .banks, { self?.banks += 1; return store.banks() }) {}
        })
    }

    func stop() {
        tasks.forEach { $0.cancel() }
    }
}

/// What the stream delivered last.
@MainActor
private final class Latest {
    var titles: [String]?
}
