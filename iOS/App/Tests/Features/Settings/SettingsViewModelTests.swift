import CoreKitTesting
import Foundation
import Testing
@testable import ReferenceApp

/// `SettingsViewModel` (`Features/Settings/`).
@MainActor
struct SettingsViewModelTests {
    @Test func theSwitchTurnsAnalyticsOffAndIsRemembered() {
        let settings = AppSettings(defaults: Self.throwawayDefaults())
        let analytics = RecordingAnalyticsClient()
        let viewModel = SettingsViewModel(settings: settings, analytics: analytics)

        viewModel.analyticsEnabled = false

        #expect(analytics.collectionEnabled == false)
        #expect(!settings.analyticsEnabled)
    }

    /// Settings in a throwaway suite, so no test sees another's choices.
    private static func throwawayDefaults() -> UserDefaults {
        UserDefaults(suiteName: "tests-\(UUID().uuidString)") ?? .standard
    }
}
