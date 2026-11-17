import DSKit
import SwiftUI

/// Shown when the store didn't open. Nothing was touched: the files stay where they were, and the next launch tries
/// again (SwiftData can't reopen in the same process).
struct  : View {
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
                checked = StoreFactory.isReachable()
            }

            Spacer()
        }
        .padding(DSSpacing.lg)
    }
}
