import CoreKit
import Foundation

/// How the screens get data that changes (the global pattern, the twin of Room's `Flow` on Android): CoreKit's
/// `AsyncStream.observing` runs the view model's read now and again whenever something observable it touched changes,
/// dropping repeats.
///
/// The read turns the models into values (`Sendable` rows): no `@Model` object leaves it. Reading `revision` inside
/// makes every save a change of the read; the screens themselves never read it.
extension TesteAppStore {
    func values<Value: Sendable & Equatable>(_ read: @escaping @MainActor () -> Value) -> AsyncStream<Value> {
        AsyncStream.observing { [weak self] in
            _ = self?.revision
            return read()
        }
    }
}
