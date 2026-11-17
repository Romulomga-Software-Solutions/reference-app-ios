import Foundation
import SwiftData
@testable import TesteApp

/// The real store over an in-memory database, with a save that can be told to fail.
@MainActor
final class TesteAppStoreMock: TesteAppStore {
    /// Kept alive with the context.
    private let container: ModelContainer

    var failsSave = false
    private(set) var saveCount = 0

    let telemetrySpy: TelemetrySpy

    init(telemetry: TelemetrySpy = TelemetrySpy()) {
        container = StoreFactory.inMemory()
        telemetrySpy = telemetry
        super.init(context: container.mainContext, telemetry: telemetry)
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
