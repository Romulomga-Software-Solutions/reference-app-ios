import DSKit
import SwiftUI

struct RootView: View {
    let launch: AppLaunch

    var body: some View {
        switch launch {
        case .ready(let dependencies):
            MainTabView { Destination.resolve($0, dependencies: dependencies) }
                .environment(\.screenTracker, dependencies.screenTracker)
                .dsToast(Binding(get: { dependencies.store.notice }, set: { dependencies.store.notice = $0 }))
                .defaultAppStorage(dependencies.settings.defaults)

        case .degraded:
            StoreRecoveryView(viewModel: StoreRecoveryViewModel(isReachable: StoreFactory.isReachable))
                .background(Color.background)
        }
    }
}
