import CoreKitTesting
import Foundation
@testable import ReferenceApp
import SwiftData

/// The real store over an in-memory database, with a save that can be told to fail.
@MainActor
final class ReferenceAppStoreMock: ReferenceAppStore {
    /// Kept alive with the context.
    private let container: ModelContainer

    var failsSave = false
    private(set) var saveCount = 0

    /// What the store reported.
    let recorded: RecordingAnalyticsClient

    init(analytics: RecordingAnalyticsClient = RecordingAnalyticsClient()) {
        container = StoreFactory.inMemory()
        recorded = analytics
        super.init(context: container.mainContext, analytics: analytics)
    }

    @discardableResult
    override func save() -> Bool {
        saveCount += 1

        guard !failsSave else {
            reportSaveFailure(CocoaError(.fileWriteUnknown))
            return false
        }

        return super.save()
    }
}
