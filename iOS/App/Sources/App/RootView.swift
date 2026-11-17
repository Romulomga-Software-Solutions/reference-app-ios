import DSKit
import SwiftUI

struct RootView: View {
    let launch: AppLaunch

    var body: some View {
        switch launch {
        case .ready(let dependencies):
            MainTabView(dependencies: dependencies)
                .defaultAppStorage(dependencies.settings.defaults)

        case .degraded:
            Destination.storeRecovery()
                .background(Color.background)
        }
    }
}
