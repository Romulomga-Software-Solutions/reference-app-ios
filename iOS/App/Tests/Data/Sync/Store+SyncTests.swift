import CoreKitAnalytics
import CoreKitPersistence
import CoreKitSync
import Foundation
import SwiftData
import Testing
@testable import ReferenceApp

/// The outbox the sync engine reads, in the app's database: oldest first, each outcome saved, and what was queued still
/// there when the database opens again (the app closed with changes waiting).
@MainActor
struct StoreSyncTests {
    private let store = ReferenceAppStoreMock()

    private func change(_ entity: String, at second: Int, subject: String = "notes") -> PendingChange {
        PendingChange(subject: subject, entityID: entity, kind: .upsert, payload: Data(entity.utf8), createdAt: Date(timeIntervalSince1970: TimeInterval(second)))
    }

    @Test func pendingIsOldestFirstAndOnlyTheSubjects() throws {
        store.queue(change("b", at: 2))
        store.queue(change("a", at: 1))
        store.queue(change("x", at: 0, subject: "other"))
        try store.saveOrThrow()

        #expect(store.pending(subject: "notes").map(\.entityID) == ["a", "b"])
    }

    @Test func eachOutcomeIsSaved() throws {
        let confirmed = change("a", at: 1)
        let refused = change("b", at: 2)
        let retried = change("c", at: 3)
        [confirmed, refused, retried].forEach(store.queue)
        try store.saveOrThrow()

        try store.confirm(confirmed.id)
        try store.reject(refused.id, reason: "invalid")
        try store.recordAttempt(retried.id)

        let pending = store.pending(subject: "notes")
        #expect(pending.map(\.entityID) == ["b", "c"])
        #expect(pending.first?.rejection == "invalid")
        #expect(pending.last?.attempts == 1)
    }

    @Test func aKindThisVersionDoesNotKnowGoesAsRefusedNeverAsAnUpsert() throws {
        store.context.insert(PendingChangeRecord(
            id: UUID(), subject: "notes", entityID: "a", kind: "archive", payload: Data(), createdAt: Date(timeIntervalSince1970: 1)
        ))
        try store.saveOrThrow()

        let pending = try #require(store.pending(subject: "notes").first)
        #expect(pending.rejection == "unknown kind: archive", "refused: the engine holds it and the record's later changes")
    }

    @Test func discardAndRemoveAllTakeOnlyWhatTheyName() throws {
        [change("a", at: 1), change("a", at: 2), change("b", at: 3), change("x", at: 4, subject: "other")].forEach(store.queue)
        try store.saveOrThrow()

        try store.discard(entityIDs: ["a"], subject: "notes")
        #expect(store.pending(subject: "notes").map(\.entityID) == ["b"])

        try store.removeAll(subject: "notes")
        #expect(store.pending(subject: "notes").isEmpty)
        #expect(store.pending(subject: "other").count == 1)
    }

    @Test func aSaveThatFailsThrowsForTheEngine() throws {
        let queued = change("a", at: 1)
        store.queue(queued)
        try store.saveOrThrow()
        store.failsSave = true

        #expect(throws: SaveFailed.self) { try store.confirm(queued.id) }
        store.failsSave = false
        #expect(store.pending(subject: "notes").count == 1, "the store undid it")
    }

    /// On disk: the app closed with a change waiting, and the next launch sends it.
    @Test func whatWasQueuedIsThereWhenTheDatabaseOpensAgain() throws {
        let file = FileManager.default.temporaryDirectory.appending(path: "outbox-\(UUID().uuidString).store")
        defer { try? FileManager.default.removeItem(at: file) }
        let queued = change("a", at: 1)

        do {
            let store = try Self.store(at: file)
            store.queue(queued)
            try store.saveOrThrow()
        }

        let reopened = try Self.store(at: file)
        #expect(reopened.pending(subject: "notes") == [queued])
    }

    static func store(at file: URL) throws -> ReferenceAppStore {
        guard case .healthy(let container) = PersistentStore.open(CurrentSchema.self, migrationPlan: MigrationPlan.self, location: .file(file)) else {
            throw CocoaError(.fileReadUnknown)
        }

        return ContainerHoldingStore(container: container)
    }
}

/// A store that keeps its container alive.
@MainActor
final class ContainerHoldingStore: ReferenceAppStore {
    private let container: ModelContainer

    init(container: ModelContainer) {
        self.container = container
        super.init(context: container.mainContext, analytics: NoopAnalyticsClient())
    }
}
