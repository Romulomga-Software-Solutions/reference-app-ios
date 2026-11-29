import CoreKit
import CoreKitNetwork
import CoreKitTesting
import Foundation
@testable import ReferenceApp
import Testing

/// What is the holidays' own: the path per year, the conversion, and the network's cancellation taken as no failure.
/// Loading once, joining a fetch, dropping stale answers and `clear()` are `KeyedResource`'s, tested in CoreKit.
@MainActor
struct HolidaysRepositoryTests {
    private let network = NetworkServingMock()

    private var calendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "America/Sao_Paulo") ?? .gmt
        return calendar
    }

    @Test func eachYearIsItsOwnRequestAndTheRowsComeSortedAndConverted() async {
        network.answer(BrasilAPI.holidays(year: 2_026), with: """
            [{"date":"2026-12-25","name":"Natal","type":"national"},
             {"date":"2026-02-17","name":"Carnaval","type":"optional"},
             {"date":"not a date","name":"Quebrado","type":"national"}]
            """)
        network.answer(BrasilAPI.holidays(year: 2_027), with: "[]")
        let repository = HolidaysRepository(network: network, calendar: calendar)

        #expect(await repository.refresh(2_026) == nil)
        #expect(await repository.refresh(2_027) == nil)

        let holidays = repository.snapshot.year(2_026).value ?? []
        #expect(holidays.map(\.name) == ["Carnaval", "Natal"], "sorted, and the bad row left out")
        #expect(holidays.map(\.kind) == [.other, .national])
        #expect(calendar.dateComponents([.year, .month, .day], from: holidays[1].date) == DateComponents(year: 2_026, month: 12, day: 25))
        #expect(repository.snapshot.year(2_027).value == [])
        #expect(network.calls == ["feriados/v1/2026", "feriados/v1/2027"])
    }

    @Test func noConnectionWithNothingShownIsTheScreensFailure() async {
        network.fail(BrasilAPI.holidays(year: 2_026), with: NetworkMonitorError.notConnected)
        let repository = HolidaysRepository(network: network)

        #expect(await repository.refresh(2_026) == .offline)
        #expect(repository.snapshot.year(2_026).status == .failed(.offline))
    }

    /// `CoreKitNetwork` reports a cancelled request in its own type: the year goes back to never asked, and the next
    /// opening asks again.
    @Test func theNetworksCancellationIsNoFailure() async {
        network.fail(BrasilAPI.holidays(year: 2_026), with: NetworkClientError.requestCancelled)
        let repository = HolidaysRepository(network: network)

        #expect(await repository.refresh(2_026) == nil)
        #expect(repository.snapshot.year(2_026).status == .idle)
    }
}
