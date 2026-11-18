import DSKit
import SwiftUI

struct RootView: View {
    let launcher: AppLauncher

    var body: some View {
        switch launcher.state {
        case .opening:
            // The tabs, and their `.onOpenURL`, don't exist yet: a link that arrives now waits for them.
            Destination.storeOpening()
                .onOpenURL { launcher.hold($0) }

        case .ready(let dependencies):
            MainTabView(dependencies: dependencies, takeHeldURL: launcher.takeHeldURL)
                .defaultAppStorage(dependencies.settings.defaults)

        case .degraded:
            Destination.storeRecovery()
                .background(Color.background)
        }
    }
}
