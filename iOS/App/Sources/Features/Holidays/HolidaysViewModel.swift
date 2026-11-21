import CoreKit
import DSKit
import Foundation
import Observation

/// The holidays of a year, read from the server (the "online" way): the repository's flow while the screen is on, and
/// the year's idempotent load. Going back to a year already read asks nothing.
@MainActor
@Observable
final class HolidaysViewModel {
    enum Content: Equatable {
        /// The cache not read yet: one frame, drawn as nothing (not the skeleton).
        case notRead

        case loading

        case failed(ServerFailure)

        case empty

        case holidays([Holiday])
    }

    private(set) var year: Int

    /// `nil` until the stream's first value.
    private(set) var holidays: Loadable<[Holiday], ServerFailure>?

    /// Shown once by the screen: a refresh that failed with the list on screen.
    var notice: DSToastMessage?

    /// "Tentar de novo": a second tap while it runs is ignored; the button reads `isRunning`.
    @ObservationIgnored let retrying = SingleFlight()

    @ObservationIgnored private let repository: HolidaysRepository

    /// Reads nothing from the cache: SwiftUI builds the view model again on every render of the parent and throws the
    /// new one away. The year comes from the injected clock.
    init(repository: HolidaysRepository, now: () -> Date, calendar: Calendar = .current) {
        self.repository = repository
        year = calendar.component(.year, from: now())
    }

    var content: Content {
        guard let holidays else { return .notRead }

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
        await refresh()
    }

    /// Pull to refresh (and the retry), in one flight: a second tap or pull while the read goes is ignored, and a
    /// failure with the list on screen keeps it and says so once.
    func refresh() async {
        await retrying.run {
            guard let failure = await repository.refresh(year), holidays?.value != nil else { return }

            notice = .refreshFailed(failure)
        }
    }

    private func show(_ year: Int) {
        self.year = year
        holidays = repository.untrackedSnapshot.year(year)
        repository.load(year)
    }
}
