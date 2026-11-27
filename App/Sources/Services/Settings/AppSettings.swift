import Foundation
import Observation

/// The app's preferences (a bridge to the system's `UserDefaults`, so it lives in `Services/`), in the defaults the
/// container hands it (a clean suite in previews and tests). Not the business data: that is the store's, in `Data/`.
@MainActor
@Observable
final class AppSettings {
    let defaults: UserDefaults

    private enum Key {
        static let analytics = "analyticsEnabled"
    }

    init(defaults: UserDefaults) {
        self.defaults = defaults
        analyticsEnabled = defaults.object(forKey: Key.analytics) as? Bool ?? true
    }

    /// "Enviar estatísticas de uso e falhas": usage and crash reports, on by default, off with one switch in Ajustes.
    var analyticsEnabled: Bool {
        didSet { defaults.set(analyticsEnabled, forKey: Key.analytics) }
    }
}
