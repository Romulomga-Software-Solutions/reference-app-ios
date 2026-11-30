import CoreKitNetwork
import CoreKitTesting
import Foundation
@testable import ReferenceApp
import Testing

/// `HolidaysViewModel` (`Features/Holidays/`): what is the view model's (the state the screen draws, the year, the
/// title, the toast). Loading once per year and dropping stale answers are the cache's, tested in CoreKit.
@MainActor
struct HolidaysViewModelTests {
    private let network = NetworkServingMock()

    /// 15 June 2026, noon UTC.
    private let now = Date(timeIntervalSince1970: 1_781_524_800)

    private func answerEveryYear() {
        for year in 2_025...2_027 {
            network.answer(BrasilAPI.holidays(year: year), with: #"[{"date":"\#(year)-12-25","name":"Natal \#(year)","type":"national"}]"#)
        }
    }

    /// Building the view model reads nothing; observing brings a year already read without asking the server again.
    @Test func aYearAlreadyReadComesWithObservingAndNothingBefore() async {
        answerEveryYear()
        let repository = HolidaysRepository(network: network)
        await repository.refresh(2_026)

        let viewModel = HolidaysViewModel(repository: repository, now: { now })
        #expect(viewModel.content == .notRead)
        #expect(String(localized: viewModel.title) == "Feriados de 2026")

        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.content == .holidays(repository.snapshot.year(2_026).value ?? []) })
    }

    @Test func observingLoadsTheYearAndShowsIt() async {
        answerEveryYear()
        let viewModel = HolidaysViewModel(repository: HolidaysRepository(network: network), now: { now })
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.holidays?.value?.map(\.name) == ["Natal 2026"] })
    }

    @Test func anotherYearFlowsInWhenTheYearChanges() async {
        answerEveryYear()
        let viewModel = HolidaysViewModel(repository: HolidaysRepository(network: network), now: { now })
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }
        #expect(await eventually { viewModel.holidays?.value != nil })

        viewModel.showNextYear()

        #expect(String(localized: viewModel.title) == "Feriados de 2027")
        #expect(await eventually { viewModel.holidays?.value?.map(\.name) == ["Natal 2027"] })

        viewModel.showPreviousYear()
        #expect(viewModel.holidays?.value?.map(\.name) == ["Natal 2026"], "a year already read, in the same frame")
    }

    @Test func aFailureWithNothingShownIsTheScreensAndTheRetryLoads() async {
        network.fail(BrasilAPI.holidays(year: 2_026), with: NetworkMonitorError.notConnected)
        let viewModel = HolidaysViewModel(repository: HolidaysRepository(network: network), now: { now })
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.content == .failed(.offline) })

        answerEveryYear()
        await viewModel.retry()

        #expect(await eventually { viewModel.holidays?.value?.isEmpty == false })
        #expect(viewModel.notice == nil, "nothing was on screen: the empty state said it")
    }

    @Test func aFailedRefreshWithTheListOnScreenKeepsItAndSaysSo() async {
        answerEveryYear()
        let repository = HolidaysRepository(network: network)
        await repository.refresh(2_026)
        let viewModel = HolidaysViewModel(repository: repository, now: { now })
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }
        #expect(await eventually { viewModel.holidays?.value != nil })
        network.fail(BrasilAPI.holidays(year: 2_026), with: NetworkResponseError.internalServerError(nil))

        await viewModel.refresh()

        #expect(viewModel.notice == .refreshFailed(.server))
        #expect(viewModel.holidays?.value?.isEmpty == false)
    }

    /// Two taps on "Tentar de novo" while the read goes: the second is ignored, held by the network's gate (never a
    /// delay), and the button reads `retrying.isRunning` meanwhile.
    @Test func twoTapsOnRetryAskTheServerOnce() async {
        answerEveryYear()
        let repository = HolidaysRepository(network: network)
        await repository.refresh(2_026)
        let viewModel = HolidaysViewModel(repository: repository, now: { now })
        let asked = network.calls.count

        network.hold()
        let first = Task { await viewModel.retry() }
        await waitUntil { network.waitingCount == 1 }

        let second = Task { await viewModel.retry() }
        #expect(await holdsThroughout(timeout: .milliseconds(200)) { network.waitingCount == 1 }, "the second tap asked nothing")
        #expect(viewModel.retrying.isRunning)

        network.release()
        await first.value
        await second.value

        #expect(network.calls.count == asked + 1)
        #expect(!viewModel.retrying.isRunning)
    }
}
