import DSKit
import SwiftUI

@main
struct ReferenceAppApp: App {
    /// Started once: the App's `init` runs once per process.
    private let launcher = AppLauncher.start()

    var body: some Scene {
        WindowGroup {
            RootView(launcher: launcher)
                .dsTheme(.default)
        }
    }
}
