import CoreKitTesting
import Foundation
import Testing
@testable import TesteApp

/// `SettingsViewModel` (`Features/Settings/Settings/`).
@MainActor
struct SettingsViewModelTests {
    @Test func theSwitchTurnsAnalyticsOffAndIsRemembered() {
        let settings = makeSettings()
        let analytics = RecordingAnalyticsClient()
        let viewModel = SettingsViewModel(settings: settings, analytics: analytics)

        viewModel.analyticsEnabled = false

        #expect(analytics.collectionEnabled == false)
        #expect(!settings.analyticsEnabled)
    }
}
