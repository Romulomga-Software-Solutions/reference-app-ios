import Foundation
import SwiftData

/// The database, versioned from day one: a field added later is a `SchemaV2` and a migration stage, never an edit here.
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

enum MigrationPlan: SchemaMigrationPlan {
    static var schemas: [any VersionedSchema.Type] {
        [SchemaV1.self]
    }

    static var stages: [MigrationStage] {
        []
    }
}

typealias ItemRecord = SchemaV1.ItemRecord
