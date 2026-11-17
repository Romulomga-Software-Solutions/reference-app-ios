import CoreKitNavigation
import Testing
@testable import TesteApp

/// `DependencyContainer.reportScreens(to:)` (`App/DependencyContainer/`): the screens reach the telemetry from the
/// navigation, by route name.
@MainActor
struct ScreenReportingTests {
    @Test func everyVisibleRouteIsReportedAsAScreen() {
        let telemetry = TelemetrySpy()
        DependencyContainer.reportScreens(to: telemetry)
        defer { NavigationDiagnostics.observe(nil) }

        NavigationDiagnostics.report(route: Destination.items.routeName)
        NavigationDiagnostics.report(route: Destination.item(.editor(itemID: nil)).routeName)

        #expect(telemetry.screens == ["items", "item_editor"])
    }
}
