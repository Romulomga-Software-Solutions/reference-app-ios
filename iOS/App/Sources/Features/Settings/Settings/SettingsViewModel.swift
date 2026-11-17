import CoreKitAnalytics
import Foundation
import Observation

/// Ajustes: the usage-statistics switch and the version.
@MainActor
@Observable
final class SettingsViewModel {
    @ObservationIgnored private let settings: AppSettings
    @ObservationIgnored private let analytics: any AnalyticsClient

    init(settings: AppSettings, analytics: any AnalyticsClient) {
        self.settings = settings
        self.analytics = analytics
    }

    /// Remembered, and every analytics engine stops or resumes at once (CoreKit).
    var analyticsEnabled: Bool {
        get { settings.analyticsEnabled }
        set {
            settings.analyticsEnabled = newValue
            analytics.setCollectionEnabled(newValue)
        }
    }

    var appVersion: String {
        let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? ""
        let build = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? ""
        return "\(version) (\(build))"
    }
}
