import Foundation
import Observation

/// The app's preferences, in the `UserDefaults` the container hands it (a clean suite in previews and tests).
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
