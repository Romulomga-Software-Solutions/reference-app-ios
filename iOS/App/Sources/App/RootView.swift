import DSKit
import SwiftUI

struct RootView: View {
    let launch: AppLaunch

    var body: some View {
        switch launch {
        case .ready(let dependencies):
            MainTabView(screenBuilder: ScreenBuilder(dependencies: dependencies))
                .environment(\.screenTracker, dependencies.screenTracker)
                .dsToast(Binding(get: { dependencies.store.notice }, set: { dependencies.store.notice = $0 }))
                .defaultAppStorage(dependencies.settings.defaults)

        case .degraded:
            StoreRecoveryView(checkAgain: StoreFactory.isReachable)
                .background(Color.background)
        }
    }
}
