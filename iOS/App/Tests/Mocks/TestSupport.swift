import Foundation
@testable import TesteApp

/// Settings in a throwaway suite, so no test sees another's choices.
@MainActor
func makeSettings() -> AppSettings {
    AppSettings(defaults: UserDefaults(suiteName: "tests-\(UUID().uuidString)") ?? .standard)
}
