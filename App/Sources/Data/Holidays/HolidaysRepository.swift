import CoreKit
import CoreKitNetwork
import Foundation

/// The holidays, read from the server and kept in memory per year (the "online" way of a subject): the data is the
/// server's and an old copy is worth nothing. The rules (one fetch per year however many screens ask, a fetch that
/// outlives the screen, stale answers dropped) are CoreKit's `KeyedResource`; this file says where the data comes from
/// and how it converts. One per container, kept in `sessionCaches`.
@MainActor
final class HolidaysRepository: SessionCache {
    struct Snapshot: CacheSnapshot {
        var years: [Int: Loadable<[Holiday], ServerFailure>] = [:]

        func year(_ year: Int) -> Loadable<[Holiday], ServerFailure> {
            years[year] ?? Loadable()
        }
    }

    private let resource: KeyedResource<Int, [Holiday], ServerFailure>

    init(network: any NetworkServing, calendar: Calendar = .current) {
        resource = KeyedResource(mapError: ServerFailure.map) { year in
            try await network.request(path: BrasilAPI.holidays(year: year), responseType: [HolidayDTO].self)
                .compactMap { $0.holiday(in: calendar) }
                .sorted { $0.date < $1.date }
        }
    }

    func snapshot(_ read: CacheRead) -> Snapshot {
        Snapshot(years: resource.entries(read))
    }

    /// The screen shows `year`: fetched the first time (or after a failure), never again once loaded.
    func load(_ year: Int) {
        resource.load(year)
    }

    /// Pull to refresh and "Tentar de novo"; the failure is for a toast.
    func refresh(_ year: Int) async -> ServerFailure? {
        await resource.refresh(year)
    }

    func clear() {
        resource.clear()
    }
}

/// A holiday as the server sends it.
struct HolidayDTO: Decodable, Sendable {
    let date: String

    let name: String

    let type: String

    /// Nil for a date the app can't read: one bad row never hides the others.
    func holiday(in calendar: Calendar) -> Holiday? {
        let parts = date.split(separator: "-").compactMap { Int($0) }

        guard parts.count == 3, let day = calendar.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2])) else { return nil }

        return Holiday(date: day, name: name, kind: type == "national" ? .national : .other)
    }
}
