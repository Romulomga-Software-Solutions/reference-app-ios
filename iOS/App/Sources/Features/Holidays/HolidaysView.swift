import CoreKit
import DSKit
import SwiftUI

struct HolidaysView: View {
    @State private var viewModel: HolidaysViewModel

    init(viewModel: HolidaysViewModel) {
        _viewModel = State(wrappedValue: viewModel)
    }

    var body: some View {
        content
            .background(Color.background.ignoresSafeArea())
            .navigationTitle(Text(viewModel.title))
            .toolbar {
                ToolbarItemGroup(placement: .topBarTrailing) {
                    Button {
                        viewModel.showPreviousYear()
                    } label: {
                        Label("Ano anterior", systemImage: Symbol.previous)
                    }
                    .accessibilityIdentifier(A11yID.holidaysPreviousYear)

                    Button {
                        viewModel.showNextYear()
                    } label: {
                        Label("Próximo ano", systemImage: Symbol.next)
                    }
                    .accessibilityIdentifier(A11yID.holidaysNextYear)
                }
            }
            .dsToast($viewModel.notice)
            .task { await viewModel.observe() }
    }

    @ViewBuilder
    private var content: some View {
        switch viewModel.content {
        case .notRead:
            Color.clear

        case .loading:
            ProgressView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)

        case .failed(let failure):
            DSEmptyState(systemImage: Symbol.offline, title: "Feriados indisponíveis", message: failure.message)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .overlay(alignment: .bottom) {
                    RetryButton(isRunning: viewModel.retrying.isRunning) { await viewModel.retry() }
                }

        case .empty:
            DSEmptyState(systemImage: Symbol.noHolidays, title: "Nenhum feriado", message: "O servidor não lista feriados para este ano.")
                .frame(maxWidth: .infinity, maxHeight: .infinity)

        case .holidays(let holidays):
            List(holidays) { holiday in
                HolidayRow(holiday: holiday)
            }
            .scrollContentBackground(.hidden)
            .refreshable { await viewModel.refresh() }
        }
    }
}

private struct HolidayRow: View {
    let holiday: Holiday

    var body: some View {
        VStack(alignment: .leading, spacing: DSSpacing.xxs) {
            Text(holiday.name)
                .font(DSTypography.body().weight(.semibold))

            Text(holiday.date, format: .dateTime.weekday(.wide).day().month(.wide))
                .font(DSTypography.footnote())
        }
        .accessibilityElement(children: .combine)
    }
}

/// "Tentar de novo" under an empty state.
private struct RetryButton: View {
    let isRunning: Bool

    let retry: () async -> Void

    var body: some View {
        Button {
            Task { await retry() }
        } label: {
            Label("Tentar de novo", systemImage: Symbol.retry)
        }
        .disabled(isRunning)
        .padding(.bottom, DSSpacing.xl)
        .accessibilityIdentifier(A11yID.retry)
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        Destination.resolve(.holidays, dependencies: .preview())
    }
    .environment(AppCoordinator())
}
#endif
