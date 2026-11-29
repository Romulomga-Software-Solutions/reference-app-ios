import Foundation
import SwiftData

// The database, versioned from day one: a version shipped is frozen (each one carries its own copy of the models), and a
// change is a new version and a migration stage, never an edit of one before it.

// MARK: - V1 (frozen)

/// The items.
enum SchemaV1: VersionedSchema {
    static let versionIdentifier = Schema.Version(1, 0, 0)

    static var models: [any PersistentModel.Type] {
        [ItemRecord.self]
    }

    /// An item as kept on disk. The business type is `Item` (`Domain/Items/`); `Data/Items/` converts.
    @Model
    final class ItemRecord {
        var id = UUID()
        var title = ""
        var note = ""
        var createdAt = Date()

        init(title: String, note: String = "") {
            self.title = title
            self.note = note
        }
    }
}

// MARK: - V2 (current)

/// The items, plus the banks synced from the server (the offline-first subject), where each subject's sync stands, and
/// the outbox of changes waiting to go.
enum SchemaV2: VersionedSchema {
    static let versionIdentifier = Schema.Version(2, 0, 0)

    static var models: [any PersistentModel.Type] {
        [ItemRecord.self, BankRecord.self, SyncStateRecord.self, PendingChangeRecord.self]
    }

    /// Same as V1.
    @Model
    final class ItemRecord {
        var id = UUID()
        var title = ""
        var note = ""
        var createdAt = Date()

        init(title: String, note: String = "") {
            self.title = title
            self.note = note
        }
    }

    /// A bank as the last sync left it. The business type is `Bank` (`Domain/Banks/`).
    @Model
    final class BankRecord {
        @Attribute(.unique)
        var ispb = ""
        var code: Int?
        var name = ""
        var fullName = ""

        init(ispb: String, code: Int?, name: String, fullName: String) {
            self.ispb = ispb
            self.code = code
            self.name = name
            self.fullName = fullName
        }
    }

    /// Where one subject's sync stands (`SyncState`), saved with the data the pull brought.
    @Model
    final class SyncStateRecord {
        @Attribute(.unique)
        var subject = ""
        var cursor: String?
        var syncedAt: Date?

        init(subject: String) {
            self.subject = subject
        }
    }

    /// One change waiting to go (`PendingChange`), saved with the record it changes.
    @Model
    final class PendingChangeRecord {
        @Attribute(.unique)
        var id = UUID()
        var subject = ""
        var entityID = ""
        var kind = ""
        var payload = Data()
        var createdAt = Date()
        var attempts = 0
        var rejection: String?

        init(id: UUID, subject: String, entityID: String, kind: String, payload: Data, createdAt: Date) {
            self.id = id
            self.subject = subject
            self.entityID = entityID
            self.kind = kind
            self.payload = payload
            self.createdAt = createdAt
        }
    }
}

// MARK: - Migration

enum MigrationPlan: SchemaMigrationPlan {
    static var schemas: [any VersionedSchema.Type] {
        [SchemaV1.self, SchemaV2.self]
    }

    /// V2 only adds tables: SwiftData moves the items as they are.
    static var stages: [MigrationStage] {
        [.lightweight(fromVersion: SchemaV1.self, toVersion: SchemaV2.self)]
    }
}

/// The version the app opens; the recovery screen checks the same one.
typealias CurrentSchema = SchemaV2

typealias ItemRecord = SchemaV2.ItemRecord
typealias BankRecord = SchemaV2.BankRecord
typealias SyncStateRecord = SchemaV2.SyncStateRecord
typealias PendingChangeRecord = SchemaV2.PendingChangeRecord
