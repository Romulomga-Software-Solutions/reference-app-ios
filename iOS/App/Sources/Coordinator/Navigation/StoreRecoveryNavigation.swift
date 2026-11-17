import SwiftUI

/// The store's recovery screen: shown by the root in place of the app when the store didn't open, so it has no route
/// and no container (it is the one screen built without one); its one dependency is the file check.
@MainActor
enum StoreRecoveryFeatureBuilder {
    static func build() -> some View {
        StoreRecoveryView(viewModel: StoreRecoveryViewModel(isReachable: StoreFactory.isReachable))
    }
}
