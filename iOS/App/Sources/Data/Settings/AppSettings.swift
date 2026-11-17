import Foundation
import Observation

/// The app's preferences, in the `UserDefaults` the container hands it (a clean suite in previews and tests).
@MainActor
@Observable
final class AppSettings {
    let defaults: UserDefaults

    private enum Key {
        static let telemetry = "telemetryEnabled"
    }

    init(defaults: UserDefaults) {
        self.defaults = defaults
        telemetryEnabled = defaults.object(forKey: Key.telemetry) as? Bool ?? true
    }

    /// Crash reports and usage, on by default, off with one switch in Ajustes.
    var telemetryEnabled: Bool {
        didSet { defaults.set(telemetryEnabled, forKey: Key.telemetry) }
    }
}
