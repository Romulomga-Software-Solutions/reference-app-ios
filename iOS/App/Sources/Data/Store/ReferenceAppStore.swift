import CoreKit
import CoreKitAnalytics
import Foundation
import Observation
import SwiftData

/// The source of truth of what the screens show: every read and every write goes through here. It hands out business
/// models (`Item`, `Domain/`); the `@Model` classes never leave `Data/`. Screens follow `values(_:)`.
///
/// A class, not a protocol: nothing swaps it. The tests subclass it over an in-memory database with a save that can be
/// told to fail (`Tests/Mocks/ReferenceAppStoreMock.swift`).
///
/// This file holds what every subject uses: saving and the values stream. The lookups, the writes and the conversion of
/// each subject live in its folder in `Data/`, one file each (`Data/Items/Store+Items.swift`, `Data/Banks/Store+Banks.swift`,
/// the outbox in `Data/Sync/Store+Sync.swift`). A method the tests' mock overrides is declared here,
/// in the class: Swift can't override a method declared in an extension.
@MainActor
@Observable
class ReferenceAppStore {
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

    /// `save()` for callers that throw (the sync engine's outbox): the same save, failing as `SaveFailed`.
    func saveOrThrow() throws {
        guard save() else { throw SaveFailed() }
    }

    /// A failed save undoes what was half done (so trying again doesn't duplicate it) and records the error (CoreKit sends
    /// only its domain and code). Saying
    /// so is the screen's: the save returns false, and the view model that asked shows its notice.
    func reportSaveFailure(_ error: any Error) {
        context.rollback()
        analytics.recordError(error, context: "save")
    }

    // MARK: - Values

    /// How the screens get data that changes (the twin of Room's `Flow` on Android): CoreKit's `AsyncStream.observing`
    /// runs the view model's read now and again after every save, dropping repeats. Reading `revision` here makes every
    /// save a change of the read; the screens themselves never read it.
    func values<Value: Sendable & Equatable>(_ read: @escaping @MainActor () -> Value) -> AsyncStream<Value> {
        AsyncStream.observing { [weak self] in
            _ = self?.revision
            return read()
        }
    }
}
