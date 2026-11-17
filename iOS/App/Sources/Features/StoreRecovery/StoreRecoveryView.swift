import DSKit
import SwiftUI

/// Shown when the store didn't open. Nothing was touched: the files stay where they were, and the next launch tries
/// again (SwiftData can't reopen in the same process). The root decides when it shows and hands it the check.
struct StoreRecoveryView: View {
    @State private var viewModel: StoreRecoveryViewModel

    init(viewModel: @autoclosure @escaping () -> StoreRecoveryViewModel) {
        _viewModel = State(wrappedValue: viewModel())
    }

    var body: some View {
        VStack(spacing: DSSpacing.lg) {
            Spacer()

            DSErrorState(
                systemImage: "externaldrive.badge.exclamationmark",
                title: "Não foi possível abrir seus dados",
                message: "Nada foi apagado. Feche o app pelo alternador e abra de novo."
            )

            if let message = viewModel.checkMessage {
                Text(message)
                    .font(DSTypography.footnote())
                    .multilineTextAlignment(.center)
            }

            DSSecondaryButton("Verificar de novo", systemImage: "arrow.clockwise") {
                viewModel.checkAgain()
            }

            Spacer()
        }
        .padding(DSSpacing.lg)
    }
}

#if DEBUG
#Preview("Ainda inacessível") {
    StoreRecoveryView(viewModel: StoreRecoveryViewModel(isReachable: { false }))
}

#Preview("Acessível de novo") {
    StoreRecoveryView(viewModel: StoreRecoveryViewModel(isReachable: { true }))
}
#endif
