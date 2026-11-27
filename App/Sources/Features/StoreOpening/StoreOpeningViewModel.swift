import Foundation
import Observation

/// While the store opens. Most launches end before anything shows: the launch screen's color, nothing more. A slow
/// opening (a migration, a big store on a slow device) says what is going on after a moment.
@MainActor
@Observable
final class StoreOpeningViewModel {
    private(set) var showsMessage = false

    @ObservationIgnored private let delay: Duration

    init(delay: Duration = .seconds(1)) {
        self.delay = delay
    }

    /// The screen's `.task`: the message after `delay`, unless the screen left first.
    func wait() async {
        do {
            try await Task.sleep(for: delay)
        } catch {
            return
        }

        showsMessage = true
    }
}
