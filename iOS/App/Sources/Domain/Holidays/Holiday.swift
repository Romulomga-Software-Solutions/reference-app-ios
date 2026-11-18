import Foundation

/// A holiday of the year, as the screens show it (the server's shape is `Data/Holidays/`'s).
struct Holiday: Identifiable, Equatable, Sendable {
    enum Kind: Equatable, Sendable {
        case national

        /// Anything else the server lists (an optional point, a regional holiday).
        case other
    }

    /// The day, at midnight of the device's calendar.
    let date: Date

    let name: String

    let kind: Kind

    /// The server has no id: a day has one holiday of a name.
    var id: String { "\(date.timeIntervalSince1970)-\(name)" }
}
