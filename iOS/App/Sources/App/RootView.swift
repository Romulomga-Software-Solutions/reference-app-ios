import DSKit
import SwiftUI

struct RootView: View {
    let launch: AppLaunch

    var body: some View {
        switch launch {
        case .ready(let dependencies):
            MainTabView { Destination.resolve($0, dependencies: dependencies) }
                .defaultAppStorage(dependencies.settings.defaults)

        case .degraded:
            StoreRecoveryFeatureBuilder.build()
                .background(Color.background)
        }
    }
}
