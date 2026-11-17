import DSKit
import Foundation
import Observation
import SwiftData

/// The source of truth of what the screens show: every read and every write goes through here. Screens get values
/// from `values(_:)` (`StoreStream.swift`), never a `@Model` object.
///
/// A class, not a protocol: nothing swaps it. The tests subclass it over an in-memory database with a save that can be
/// told to fail (`Tests/Mocks/TesteAppStoreMock.swift`).
///
/// This file holds what every feature uses: saving and the lookups. The writes of each subject live beside its
/// feature, as extensions (`Features/Items/Store+Items.swift`). A method the tests' mock overrides is declared here,
/// in the class: Swift can't override a method declared in an extension.
@MainActor
@Observable
class TesteAppStore {
    let context: ModelContext
    /// Goes up on every save; `values(_:)` reads it so every save counts. The screens never read it.
    private(set) var revision = 0
    /// A message the root shows once (a failed save).
    var notice: DSToastMessage?

    @ObservationIgnored let telemetry: any TelemetryLogging

    init(context: ModelContext, telemetry: any TelemetryLogging) {
        self.context = context
        self.telemetry = telemetry
        context.autosaveEnabled = false
    }

    // MARK: - Saving

    @discardableResult
    func save() -> Bool {
        do {
            if context.hasChanges {
                try context.save()
            }
            revision += 1
            return true
        } catch {
            reportSaveFailure(error)
            return false
        }
    }

    /// A failed save undoes what was half done (so trying again doesn't duplicate it) and says so at the root. The
    /// screen that saved stays open with what was typed.
    func reportSaveFailure(_ error: any Error) {
        context.rollback()
        notice = DSToastMessage("Não foi possível salvar. Tente de novo.", style: .error)
        telemetry.recordError(error, context: "save")
    }

    // MARK: - Lookups

    func items() -> [Item] {
        let descriptor = FetchDescriptor<Item>(sortBy: [SortDescriptor(\.createdAt, order: .reverse)])
        return (try? context.fetch(descriptor)) ?? []
    }

    func item(id: UUID) -> Item? {
        var descriptor = FetchDescriptor<Item>(predicate: #Predicate { $0.id == id })
        descriptor.fetchLimit = 1
        return try? context.fetch(descriptor).first
    }
}
