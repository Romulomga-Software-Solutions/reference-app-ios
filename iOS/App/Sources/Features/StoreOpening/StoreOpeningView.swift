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

            if viewModel.showsMessage {
                VStack(spacing: DSSpacing.md) {
                    ProgressView()
                        .tint(.white)

                    Text("Preparando seus dados…")
                        .font(DSTypography.body())
                        .foregroundStyle(.white)
                }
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
