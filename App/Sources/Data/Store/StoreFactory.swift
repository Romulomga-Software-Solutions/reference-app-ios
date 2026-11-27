import CoreKitPersistence
import Foundation
import SwiftData

/// Where the store lives. CoreKit opens it as healthy or degraded and never deletes the file.
enum StoreFactory {
    static let fileName = "ReferenceApp.store"

    static func open(forceDegraded: Bool) -> StoreOpening {
        PersistentStore.open(CurrentSchema.self, migrationPlan: MigrationPlan.self, location: try location(), forceDegraded: forceDegraded)
    }

    static func isReachable() -> Bool {
        PersistentStore.locationIsReachable(CurrentSchema.self, location: try location())
    }

    static func location() throws -> StoreLocation {
        let support = try FileManager.default.url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true)
        return .file(support.appendingPathComponent(fileName))
    }

    #if DEBUG
    /// A fresh database in memory, for the preview container and the tests' store.
    static func inMemory() -> ModelContainer {
        guard case .healthy(let container) = PersistentStore.open(CurrentSchema.self, migrationPlan: MigrationPlan.self, location: .inMemory) else {
            preconditionFailure("an in-memory store always opens")
        }

        return container
    }
    #endif
}
