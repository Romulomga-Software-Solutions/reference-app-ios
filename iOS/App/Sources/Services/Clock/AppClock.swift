import Foundation
import Observation
import UIKit

/// "Now", injected: refreshed at midnight and on every return to the app, so what depends on the day turns over by
/// itself. No screen reads `Date.now` for a rule (the architecture test forbids it in views and view models): the
/// builder hands `clock` to the view model that needs the day. A system bridge, so it lives in `Services/`, the one
/// place allowed to observe a notification.
@MainActor
@Observable
final class AppClock {
    private(set) var now = Date()
    @ObservationIgnored private var observer: NSObjectProtocol?

    init() {
        observer = NotificationCenter.default.addObserver(forName: UIApplication.significantTimeChangeNotification, object: nil, queue: .main) { [weak self] _ in
            MainActor.assumeIsolated { self?.refresh() }
        }
    }

    func refresh() {
        now = Date()
    }
}
