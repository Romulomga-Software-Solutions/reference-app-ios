import Foundation

/// An item, as the business knows it: what the store hands out, what the screens show and what the rules work on. It
/// knows nothing of how it is kept (`ItemRecord`, in `Data/`).
struct Item: Identifiable, Equatable, Sendable {
    let id: UUID
    var title: String
    var note: String
    let createdAt: Date
}
