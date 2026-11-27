import CoreKitPersistence
import Foundation
import SwiftData
import Testing
@testable import ReferenceApp

/// An installed V1 database opens on the current schema with its items: freezing V1 before adding V2 is what makes the
/// stage migrate (skip the freeze and V1 silently becomes V2, and every installed store fails to open).
@MainActor
struct MigrationTests {
    @Test func aV1DatabaseOpensOnTheCurrentSchemaWithItsItems() throws {
        let file = FileManager.default.temporaryDirectory.appending(path: "migration-\(UUID().uuidString).store")
        defer { try? FileManager.default.removeItem(at: file) }

        do {
            let v1 = try ModelContainer(
                for: Schema(versionedSchema: SchemaV1.self),
                configurations: ModelConfiguration(url: file)
            )
            v1.mainContext.insert(SchemaV1.ItemRecord(title: "De antes", note: "V1"))
            try v1.mainContext.save()
        }

        let store = try StoreSyncTests.store(at: file)

        #expect(store.items().map(\.title) == ["De antes"])
        #expect(store.banks().isEmpty)
        #expect(store.pending(subject: BanksSync.subject).isEmpty)
    }

    @Test func theCurrentSchemaIsTheLastVersion() {
        #expect(MigrationPlan.schemas.last == CurrentSchema.self)
        #expect(MigrationPlan.stages.count == MigrationPlan.schemas.count - 1)
    }
}
