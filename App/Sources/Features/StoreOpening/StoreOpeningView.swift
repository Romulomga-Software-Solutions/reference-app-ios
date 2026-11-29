import DSKit
import SwiftUI

/// Shown while the store opens: the launch screen's color (`UILaunchScreen` is `Accent`), so a quick launch looks like
/// the launch screen staying a moment longer, and the message only when it takes a while.
struct StoreOpeningView: View {
    @State private var viewModel: StoreOpeningViewModel

    init(viewModel: StoreOpeningViewModel) {
        _viewModel = State(wrappedValue: viewModel)
    }

    var body: some View {
        ZStack {
            Color.accent
                .ignoresSafeArea()

            // On the accent color: the spinner and the caption take `onAccent` (the app's tint is the accent itself).
            if viewModel.showsMessage {
                DSLoadingState(message: "Preparando seus dados…")
                    .tint(Color.onAccent)
                    .foregroundStyle(Color.onAccent)
                    .transition(.opacity)
            }
        }
        .animation(.easeInOut, value: viewModel.showsMessage)
        .task { await viewModel.wait() }
    }
}

#if DEBUG
#Preview {
    StoreOpeningView(viewModel: StoreOpeningViewModel(delay: .zero))
}
#endif
