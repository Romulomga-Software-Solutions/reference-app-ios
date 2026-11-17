import CoreKitAnalytics
import CoreKitFirebase
import FirebaseAnalytics
import FirebaseCore
import FirebaseCrashlytics
import Foundation

/// The closed list of events. Parameters are counts and switches only: never a name, typed text, an address, a
/// coordinate or anything that identifies someone. Adding an event means adding a case here, in plain sight.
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

/// What the app reports: the closed list of events, the screens and the non-fatal errors.
@MainActor
protocol TelemetryLogging: AnyObject {
    func setEnabled(_ enabled: Bool)
    func log(_ event: AppEvent)
    func screen(_ name: String)
    /// A non-fatal error. Only the error's type and code travel: never its message, which may quote data.
    func recordError(_ error: any Error, context: String)
}

/// Crash reports and usage, on by default, off with one switch in Ajustes. Starts only with
/// `Resources/GoogleService-Info.plist` (outside git); UI tests get one that never turns on.
@MainActor
final class FirebaseTelemetry: TelemetryLogging {
    private var isEnabled = false
    private var started = false
    private let isAllowed: Bool

    init(enabled: Bool, isAllowed: Bool) {
        self.isAllowed = isAllowed
        setEnabled(enabled)
    }

    func setEnabled(_ enabled: Bool) {
        isEnabled = enabled && isAllowed

        if isEnabled {
            startIfNeeded()
        }

        applyToFirebase(isEnabled)
    }

    private func startIfNeeded() {
        guard !started else { return }
        started = true
        Analytics.start(engines: [.firebase()], policy: .storeBuildsOnly)
    }

    private func applyToFirebase(_ enabled: Bool) {
        // Only an app Firebase was set up in has something to switch; calling it before `configure()` traps.
        guard FirebaseApp.app() != nil else { return }
        FirebaseAnalytics.Analytics.setAnalyticsCollectionEnabled(enabled)
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(enabled)
    }

    func log(_ event: AppEvent) {
        guard isEnabled else { return }
        Analytics.shared.log(event.name, parameters: event.parameters)
    }

    func screen(_ name: String) {
        guard isEnabled else { return }
        Analytics.shared.screen(name)
    }

    func recordError(_ error: any Error, context: String) {
        guard isEnabled else { return }
        let nsError = error as NSError
        Analytics.shared.recordError(NSError(domain: nsError.domain, code: nsError.code), context: context)
    }
}
