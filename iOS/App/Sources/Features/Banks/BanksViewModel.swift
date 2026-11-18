import CoreKit
import CoreKitSync
import DSKit
import Foundation
import Observation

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

        /// Never synced and no connection: the way out is the connection.
        case needsConnection

        /// Never synced, and the server failed: nothing to show yet.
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

        if let failure = values.status.lastFailure, !values.status.isSyncing {
            return failure == .offline ? .needsConnection : .unavailable(failure)
        }

        return .loading
    }

    /// Under the list: how old the copy is, or why it is not newer.
    var statusLine: LocalizedStringResource? {
        let status = values.status

        guard let syncedAt = status.syncedAt else { return nil }

        if status.isSyncing { return "Atualizando…" }

        let day = Self.day(syncedAt)

        switch status.lastFailure {
        case .offline: return "Sem conexão: mostrando a cópia de \(day)"
        case .server: return "Não foi possível atualizar: mostrando a cópia de \(day)"
        case nil: return "Atualizado \(Self.relative(syncedAt, to: now()))"
        }
    }

    static func day(_ date: Date) -> String {
        date.formatted(.dateTime.day().month(.twoDigits))
    }

    /// "há 3 horas", against the injected clock (the system's `.relative` style reads the real one).
    static func relative(_ date: Date, to now: Date) -> String {
        RelativeDateTimeFormatter().localizedString(for: date, relativeTo: now)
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
