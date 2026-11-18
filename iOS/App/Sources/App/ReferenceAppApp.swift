import DSKit
import SwiftUI

@main
struct ReferenceAppApp: App {
    private let launch = DependencyContainer.makeForLaunch()

    var body: some Scene {
        WindowGroup {
            RootView(launch: launch)
                .dsTheme(.default)
        }
    }
}
