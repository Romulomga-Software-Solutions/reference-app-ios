import CoreKit
import DSKit
import Foundation
import Observation

/// The holidays of a year, read from the server (the "online" way): the repository's cached value for the first frame,
/// its flow while the screen is on, and the year's idempotent load. Going back to a year already read asks nothing.
@MainActor
@Observable
final class HolidaysViewModel {
    enum Content: Equatable {
        case loading

        case failed(ServerFailure)

        case empty

        case holidays([Holiday])
    }

    private(set) var year: Int

    private(set) var holidays: Loadable<[Holiday], ServerFailure>

    /// Shown once by the screen: a refresh that failed with the list on screen.
    var notice: DSToastMessage?

    /// "Tentar de novo": a second tap while it runs is ignored; the button reads `isRunning`.
    @ObservationIgnored let retrying = SingleFlight()

    @ObservationIgnored private let repository: HolidaysRepository

    /// No side effect: reading the cache is not one, and it paints a year already read without the skeleton.
    init(repository: HolidaysRepository, now: () -> Date, calendar: Calendar = .current) {
        let year = calendar.component(.year, from: now())

        self.repository = repository
        self.year = year
        holidays = repository.untrackedSnapshot.year(year)
    }

    var content: Content {
        if let value = holidays.value { return value.isEmpty ? .empty : .holidays(value) }

        if case .failed(let failure) = holidays.status { return .failed(failure) }

        return .loading
    }

    var title: LocalizedStringResource { "Feriados de \(String(year))" }

    // MARK: - Actions

    /// The screen's `.task`: the year's load (a no-op once loaded), then the cache's flow until the screen leaves. The
    /// read follows `year`, so another year flows in as soon as it changes.
    func observe() async {
        repository.load(year)

        for await holidays in repository.values({ [weak self] snapshot in snapshot.year(self?.year ?? 0) }) {
            self.holidays = holidays
        }
    }

    func showPreviousYear() {
        show(year - 1)
    }

    func showNextYear() {
        show(year + 1)
    }

    func retry() async {
        await retrying.run { await refresh() }
    }

    /// Pull to refresh (and the retry): a failure with the list on screen keeps it and says so once.
    func refresh() async {
        guard let failure = await repository.refresh(year), holidays.value != nil else { return }

        notice = .refreshFailed(failure)
    }

    private func show(_ year: Int) {
        self.year = year
        holidays = repository.untrackedSnapshot.year(year)
        repository.load(year)
    }
}
