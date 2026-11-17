import SwiftUI

/// Ajustes: one screen, the tab root. Its pushed screens get a `SettingsDestination` enum here when they arrive.
@MainActor
enum SettingsFeatureBuilder {
    static func buildSettings(dependencies: DependencyContainer) -> some View {
        SettingsView(viewModel: SettingsViewModel(settings: dependencies.settings, telemetry: dependencies.telemetry))
    }
}
