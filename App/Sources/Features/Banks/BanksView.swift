import DSKit
import SwiftUI

struct BanksView: View {
    @State private var viewModel: BanksViewModel

    init(viewModel: BanksViewModel) {
        _viewModel = State(wrappedValue: viewModel)
    }

    var body: some View {
        content
            .background(Color.background.ignoresSafeArea())
            .navigationTitle("Bancos")
            .searchable(text: $viewModel.query, prompt: "Nome ou código")
            .dsToast($viewModel.notice)
            .task { await viewModel.observe() }
    }

    private var retryButton: some View {
        Button {
            Task { await viewModel.retry() }
        } label: {
            Label("Tentar de novo", systemImage: Symbol.retry)
        }
        .disabled(viewModel.retrying.isRunning)
        .padding(.bottom, DSSpacing.xl)
        .accessibilityIdentifier(A11yID.retry)
    }

    @ViewBuilder private var content: some View {
        switch viewModel.content {
        case .notRead:
            Color.clear

        case .loading:
            DSLoadingState(message: "Baixando a lista de bancos")
                .frame(maxWidth: .infinity, maxHeight: .infinity)

        case .needsConnection:
            DSEmptyState(systemImage: Symbol.offline, title: "Lista indisponível", message: "Conecte-se à internet para baixar a lista.")
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .overlay(alignment: .bottom) { retryButton }

        case .unavailable(let failure):
            DSEmptyState(systemImage: Symbol.offline, title: "Lista indisponível", message: failure.message)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .overlay(alignment: .bottom) { retryButton }

        case .noMatch:
            DSEmptyState(systemImage: Symbol.search, title: "Nenhum banco encontrado", message: "Tente outro nome ou código.")
                .frame(maxWidth: .infinity, maxHeight: .infinity)

        case .banks(let banks):
            List {
                Section {
                    ForEach(banks) { bank in
                        BankRow(bank: bank)
                    }
                } footer: {
                    if let statusLine = viewModel.statusLine {
                        Text(statusLine)
                            .accessibilityIdentifier(A11yID.banksStatus)
                    }
                }
            }
            .scrollContentBackground(.hidden)
            .refreshable { await viewModel.refresh() }
        }
    }
}

private struct BankRow: View {
    let bank: Bank

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: DSSpacing.md) {
            Text(bank.formattedCode ?? "—")
                .font(DSTypography.body().monospacedDigit())
                .foregroundStyle(.secondary)

            VStack(alignment: .leading, spacing: DSSpacing.xxs) {
                Text(bank.name)
                    .font(DSTypography.body().weight(.semibold))

                if bank.fullName != bank.name {
                    Text(bank.fullName)
                        .font(DSTypography.footnote())
                }
            }
        }
        .accessibilityElement(children: .combine)
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        Destination.resolve(.banks, dependencies: .preview())
    }
    .environment(AppCoordinator())
}
#endif
