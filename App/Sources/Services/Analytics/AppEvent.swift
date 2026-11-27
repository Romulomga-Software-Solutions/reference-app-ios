import CoreKitAnalytics

/// The closed list of events the app reports. Parameters are counts and switches only: never a name, typed text, an
/// address, a coordinate or anything that identifies someone. Adding an event means adding a case here, in plain
/// sight.
///
/// Where the events go is CoreKit's: `Analytics.shared` hands each one to every engine the app started in
/// `DependencyContainer+Live.swift` (Firebase Analytics + Crashlytics here; Mixpanel would be one more engine there),
/// honours the user's switch in Ajustes and sends errors without their message. Tests use CoreKitTesting's
/// `RecordingAnalyticsClient`.
enum AppEvent {
    case itemCreated(hasNote: Bool)

    var name: String {
        switch self {
        case .itemCreated: "item_created"
        }
    }

    var parameters: [String: AnalyticsValue] {
        switch self {
        case .itemCreated(let hasNote): ["has_note": .bool(hasNote)]
        }
    }
}

extension AnalyticsClient {
    /// `analytics.log(.itemCreated(hasNote: true))`: only the app's own events, by name.
    func log(_ event: AppEvent) {
        log(event.name, parameters: event.parameters)
    }
}
