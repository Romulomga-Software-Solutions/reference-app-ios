import CoreKitSync
import Foundation
import SwiftData

/// The outbox and where each subject's sync stands, in the app's database: CoreKit's `SyncEngine` runs the rules, and
/// the tables are the app's (`PendingChangeRecord`, `SyncStateRecord`), so a CoreKit release never touches this
/// schema's migrations. A subject that sends changes inserts its `PendingChangeRecord` with `queue(_:)` in the same save
/// as the record it changes, then calls the engine's `pushPending()`.
extension ReferenceAppStore: Outbox {
    // MARK: - Outbox

    func pending(subject: String) -> [PendingChange] {
        let descriptor = FetchDescriptor<PendingChangeRecord>(
            predicate: #Predicate { $0.subject == subject },
            sortBy: [SortDescriptor(\.createdAt)]
        )

        return ((try? context.fetch(descriptor)) ?? []).map(\.change)
    }

    func confirm(_ id: UUID) throws {
        try edit(id) { context.delete($0) }
    }

    func reject(_ id: UUID, reason: String) throws {
        try edit(id) { $0.rejection = reason }
    }

    func recordAttempt(_ id: UUID) throws {
        try edit(id) { $0.attempts += 1 }
    }

    func discard(entityIDs: Set<String>, subject: String) throws {
        let ids = Array(entityIDs)

        try deleteChanges(where: #Predicate { $0.subject == subject && ids.contains($0.entityID) })
    }

    func removeAll(subject: String) throws {
        try deleteChanges(where: #Predicate { $0.subject == subject })
    }

    // MARK: - Queueing

    /// Adds the change to the outbox without saving: the caller saves it with the record it changes.
    func queue(_ change: PendingChange) {
        context.insert(PendingChangeRecord(
            id: change.id,
            subject: change.subject,
            entityID: change.entityID,
            kind: change.kind.rawValue,
            payload: change.payload,
            createdAt: change.createdAt
        ))
    }

    // MARK: - Sync state

    func syncState(subject: String) -> SyncState {
        guard let record = syncStateRecord(subject: subject) else { return SyncState() }

        return SyncState(cursor: record.cursor, syncedAt: record.syncedAt)
    }

    /// Sets the state without saving: the caller saves it with the data the pull brought.
    func setSyncState(_ state: SyncState, subject: String) {
        let record = syncStateRecord(subject: subject) ?? {
            let record = SyncStateRecord(subject: subject)
            context.insert(record)
            return record
        }()

        record.cursor = state.cursor
        record.syncedAt = state.syncedAt
    }

    // MARK: - Private

    private func syncStateRecord(subject: String) -> SyncStateRecord? {
        try? context.fetch(FetchDescriptor<SyncStateRecord>(predicate: #Predicate { $0.subject == subject })).first
    }

    private func edit(_ id: UUID, _ change: (PendingChangeRecord) -> Void) throws {
        guard let record = try context.fetch(FetchDescriptor<PendingChangeRecord>(predicate: #Predicate { $0.id == id })).first else { return }

        change(record)
        try saveOrThrow()
    }

    private func deleteChanges(where predicate: Predicate<PendingChangeRecord>) throws {
        for record in try context.fetch(FetchDescriptor(predicate: predicate)) {
            context.delete(record)
        }

        try saveOrThrow()
    }
}

extension PendingChangeRecord {
    /// A kind this version doesn't know (written by a newer one) is never guessed: sending a deletion as an upsert would
    /// bring the record back. It goes to the engine as refused, which holds the record's later changes and shows it in
    /// `SyncStatus.rejectedCount`; the row stays in the outbox, untouched, for the version that knows it.
    var change: PendingChange {
        let known = PendingChange.Kind(rawValue: kind)

        return PendingChange(
            id: id,
            subject: subject,
            entityID: entityID,
            kind: known ?? .upsert,
            payload: payload,
            createdAt: createdAt,
            attempts: attempts,
            rejection: known == nil ? (rejection ?? "unknown kind: \(kind)") : rejection
        )
    }
}

/// A save that failed, for the engine (which reports it through `mapError`). The store already undid the half done
/// change and recorded the error.
struct SaveFailed: Error {}
