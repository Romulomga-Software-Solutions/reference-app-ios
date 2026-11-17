import Foundation
import Testing
@testable import TesteApp

/// `SettingsViewModel` (`Features/Settings/Settings/`).
@MainActor
struct SettingsViewModelTests {
    @Test func theSwitchTurnsTelemetryOffAndIsRemembered() {
        let settings = makeSettings()
        let telemetry = TelemetrySpy()
        let viewModel = SettingsViewModel(settings: settings, telemetry: telemetry)

        viewModel.telemetryEnabled = false

        #expect(telemetry.enabled == false)
        #expect(!settings.telemetryEnabled)
    }
}
