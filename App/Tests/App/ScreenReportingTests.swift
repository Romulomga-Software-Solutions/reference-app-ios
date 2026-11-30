import CoreKitNavigation
import CoreKitTesting
@testable import ReferenceApp
import Testing

/// `DependencyContainer.reportScreens(to:)` (`App/DependencyContainer/`): the screens reach the analytics from the
/// navigation, by route name.
@MainActor
struct ScreenReportingTests {
    @Test func everyVisibleRouteIsReportedAsAScreen() {
        let analytics = RecordingAnalyticsClient()
        DependencyContainer.reportScreens(to: analytics)
        defer { NavigationDiagnostics.observe(nil) }

        NavigationDiagnostics.report(route: Destination.items.routeName)
        NavigationDiagnostics.report(route: Destination.itemEditor(itemID: nil).routeName)

        #expect(analytics.screens == ["items", "item_editor"])
    }
}
