import DSKit
import SwiftUI

@main
struct TesteAppApp: App {
    private let launch = DependencyContainer.makeForLaunch()

    var body: some Scene {
        WindowGroup {
            RootView(launch: launch)
                .dsTheme(DSTheme(appName: "Teste App", primary: Color.accent))
        }
    }
}
