import CoreKitAnalytics
import Foundation
import Observation
import SwiftData

/// The source of truth of what the screens show: every read and every write goes through here. It hands out business
/// models (`Item`, `Domain/`); the `@Model` classes never leave `Data/`. Screens follow `values(_:)` (`StoreStream.swift`).
///
/// A class, not a protocol: nothing swaps it. The tests subclass it over an in-memory database with a save that can be
/// told to fail (`Tests/Mocks/TesteAppStoreMock.swift`).
///
/// This file holds what every subject uses: saving. The lookups, the writes and the conversion of each subject live in
/// its folder in `Data/`, as extensions (`Data/Items/Store+Items.swift`). A method the tests' mock overrides is declared here,
/// in the class: Swift can't override a method declared in an extension.
@MainActor
@Observable
class TesteAppStore {
    let context: ModelContext
    /// Goes up on every save; `values(_:)` reads it so every save counts. The screens never read it.
    private(set) var revision = 0

    @ObservationIgnored let analytics: any AnalyticsClient

    init(context: ModelContext, analytics: any AnalyticsClient) {
        self.context = context
        self.analytics = analytics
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

    /// A failed save undoes what was half done (so trying again doesn't duplicate it) and records the error (CoreKit sends
    /// only its domain and code). Saying
    /// so is the screen's: the save returns false, and the view model that asked shows its notice.
    func reportSaveFailure(_ error: any Error) {
        context.rollback()
        analytics.recordError(error, context: "save")
    }
}
