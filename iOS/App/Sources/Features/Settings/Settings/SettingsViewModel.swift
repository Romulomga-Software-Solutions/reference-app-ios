import Foundation
import Observation

/// Ajustes: the telemetry switch and the version.
@MainActor
@Observable
final class SettingsViewModel {
    @ObservationIgnored private let settings: AppSettings
    @ObservationIgnored private let telemetry: any TelemetryLogging

    init(settings: AppSettings, telemetry: any TelemetryLogging) {
        self.settings = settings
        self.telemetry = telemetry
    }

    var telemetryEnabled: Bool {
        get { settings.telemetryEnabled }
        set {
            settings.telemetryEnabled = newValue
            telemetry.setEnabled(newValue)
        }
    }

    var appVersion: String {
        let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? ""
        let build = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? ""
        return "\(version) (\(build))"
    }
}
