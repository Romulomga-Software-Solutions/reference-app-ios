import CoreKit
import CoreKitSync
import DSKit
import Foundation
import Observation
import SwiftUI

/// The banks, read from the database (the "offline-first" way): the list is there even without a connection, and the
/// sync engine feeds it. Opening the screen asks for a sync when the copy is older than a day; pulling it, always.
@MainActor
@Observable
final class BanksViewModel {
    struct Values: Equatable, Sendable {
        var banks: [Bank]

        var status: SyncStatus<ServerFailure>
    }

    enum Content: Equatable {
        /// Never synced and on its way.
        case loading

        /// Never synced, and the last try failed: nothing to show yet.
        case unavailable(ServerFailure)

        case noMatch

        case banks([Bank])
    }

    var query = ""

    private(set) var values: Values

    /// Shown once by the screen: a pull to refresh that failed (the copy on screen stays).
    var notice: DSToastMessage?

    /// "Tentar de novo": a second tap while it runs is ignored; the button reads `isRunning`.
    @ObservationIgnored let retrying = SingleFlight()

    @ObservationIgnored private let repository: BanksRepository

    @ObservationIgnored private let now: () -> Date

    /// No side effect: reading the database is not one, and it paints the last copy at once.
    init(repository: BanksRepository, now: @escaping () -> Date) {
        self.repository = repository
        self.now = now
        values = Values(banks: repository.banks(matching: ""), status: repository.status)
    }

    var content: Content {
        let banks = BankSearch.filter(values.banks, query: query)

        if !banks.isEmpty { return .banks(banks) }

        if !values.banks.isEmpty { return .noMatch }

        if let failure = values.status.lastFailure, !values.status.isSyncing { return .unavailable(failure) }

        return .loading
    }

    /// Under the list: how old the copy is, or why it is not newer.
    var statusLine: String? {
        let status = values.status

        guard let syncedAt = status.syncedAt else { return nil }

        if status.isSyncing { return String(localized: "Atualizando…") }

        let day = syncedAt.formatted(.dateTime.day().month(.twoDigits))

        switch status.lastFailure {
        case .offline: return String(localized: "Sem conexão: mostrando a cópia de \(day)")
        case .server: return String(localized: "Não foi possível atualizar: mostrando a cópia de \(day)")
        case nil: return String(localized: "Atualizado \(syncedAt.formatted(.relative(presentation: .named, unitsStyle: .wide)))")
        }
    }

    /// What the empty screen says when the list never came: offline, the way out is the connection.
    func unavailableMessage(_ failure: ServerFailure) -> LocalizedStringKey {
        failure == .offline ? "Conecte-se à internet para baixar a lista." : failure.message
    }

    // MARK: - Actions

    /// The screen's `.task`: a sync when the copy is stale (the run is the engine's, leaving never cancels it), then
    /// the database and the sync's flow until the screen leaves.
    func observe() async {
        repository.syncIfStale()

        for await values in repository.values({ Values(banks: $0.banks(matching: ""), status: $0.status) }) {
            self.values = values
        }
    }

    func retry() async {
        await retrying.run { await refresh() }
    }

    /// Pull to refresh: a failure with the list on screen keeps it and says so once.
    func refresh() async {
        guard let failure = await repository.refresh(), !values.banks.isEmpty else { return }

        notice = .refreshFailed(failure)
    }
}
