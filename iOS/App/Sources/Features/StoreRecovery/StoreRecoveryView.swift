import DSKit
import SwiftUI

/// Shown when the store didn't open. Nothing was touched: the files stay where they were, and the next launch tries
/// again (SwiftData can't reopen in the same process). The root decides when it shows and hands it the check.
struct StoreRecoveryView: View {
    /// Whether the store's files are reachable again; the root passes `StoreFactory.isReachable`.
    let checkAgain: () -> Bool

    @State private var checked: Bool?

    var body: some View {
        VStack(spacing: DSSpacing.lg) {
            Spacer()

            DSErrorState(
                systemImage: "externaldrive.badge.exclamationmark",
                title: "Não foi possível abrir seus dados",
                message: "Nada foi apagado. Feche o app pelo alternador e abra de novo."
            )

            if let checked {
                Text(checked ? "O arquivo está acessível. Feche e abra o app para tentar de novo." : "O arquivo ainda não está acessível.")
                    .font(DSTypography.footnote())
                    .multilineTextAlignment(.center)
            }

            DSSecondaryButton("Verificar de novo", systemImage: "arrow.clockwise") {
                checked = checkAgain()
            }

            Spacer()
        }
        .padding(DSSpacing.lg)
    }
}

#Preview("Ainda inacessível") {
    StoreRecoveryView(checkAgain: { false })
}

#Preview("Acessível de novo") {
    StoreRecoveryView(checkAgain: { true })
}
