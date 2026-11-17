import Foundation
@testable import TesteApp

@MainActor
final class TelemetrySpy: TelemetryLogging {
    private(set) var events: [String] = []
    private(set) var errors: [String] = []
    private(set) var enabled: Bool?

    func setEnabled(_ enabled: Bool) { self.enabled = enabled }

    func log(_ event: AppEvent) { events.append(event.name) }

    func screen(_ name: String) {}

    func recordError(_ error: any Error, context: String) { errors.append(context) }
}
