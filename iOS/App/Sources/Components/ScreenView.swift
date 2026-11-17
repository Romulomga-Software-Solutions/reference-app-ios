import SwiftUI

/// Reports a screen to the telemetry. The root sets it from the container; nothing else knows about telemetry.
struct ScreenTracker {
    let report: @MainActor (String) -> Void

    static let none = ScreenTracker { _ in }
}

extension EnvironmentValues {
    @Entry var screenTracker = ScreenTracker.none
}

extension View {
    /// The screen's name for the usage statistics: a fixed name, never data.
    func screenView(_ name: String) -> some View {
        modifier(ScreenViewReporter(name: name))
    }
}

private struct ScreenViewReporter: ViewModifier {
    @Environment(\.screenTracker) private var screenTracker
    let name: String

    func body(content: Content) -> some View {
        content.onAppear { screenTracker.report(name) }
    }
}
