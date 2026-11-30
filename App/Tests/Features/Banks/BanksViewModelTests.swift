import CoreKitNetwork
import CoreKitSync
import CoreKitTesting
import Foundation
@testable import ReferenceApp
import Testing

/// `BanksViewModel` (`Features/Banks/`): what is the view model's (the state the screen draws, the search, the status
/// line, the toast). What a sync writes is `BanksSync`'s; when it runs, the engine's and `BanksRepository`'s.
@MainActor
struct BanksViewModelTests {
    private let store = ReferenceAppStoreMock()
    private let network = NetworkServingMock()
    private let now = Date(timeIntervalSince1970: 1_781_524_800)

    private static let banks = """
        [{"ispb":"00000000","name":"BCO DO BRASIL S.A.","code":1,"fullName":"Banco do Brasil S.A."},
         {"ispb":"60701190","name":"ITAÚ UNIBANCO S.A.","code":341,"fullName":"Itaú Unibanco S.A."}]
        """

    private func make() -> (BanksViewModel, SyncEngine<BanksSync, ServerFailure>) {
        let engine = SyncEngine(subject: BanksSync(store: store, network: network), outbox: store, mapError: ServerFailure.map, now: { [now] in now })
        return (BanksViewModel(repository: BanksRepository(store: store, engine: engine), now: { [now] in now }), engine)
    }

    @Test func theFirstOpeningDownloadsTheListAndShowsIt() async {
        network.answer(BrasilAPI.banks, with: Self.banks)
        let (viewModel, _) = make()
        #expect(viewModel.content == .notRead, "building the view model reads nothing")

        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { (viewModel.values?.banks ?? []).count == 2 && viewModel.values?.status.isSyncing == false })
        #expect(viewModel.statusLine.map { String(localized: $0) } == "Atualizado \(BanksViewModel.relative(now, to: now))")
    }

    @Test func theFirstOpeningOfflineSaysToConnect() async {
        network.fail(BrasilAPI.banks, with: NetworkMonitorError.notConnected)
        let (viewModel, _) = make()
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.content == .needsConnection })
    }

    /// Offline with a copy: the copy stays, and the line under it says how old it is.
    @Test func offlineWithACopyShowsItAndSaysFromWhen() async {
        network.answer(BrasilAPI.banks, with: Self.banks)
        let (viewModel, engine) = make()
        await engine.sync()
        network.fail(BrasilAPI.banks, with: NetworkMonitorError.notConnected)
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        await engine.sync()

        let expected = "Sem conexão: mostrando a cópia de \(BanksViewModel.day(now))"
        #expect(await eventually { viewModel.statusLine.map { String(localized: $0) } == expected })
        #expect((viewModel.values?.banks ?? []).count == 2)
    }

    @Test func theSearchFiltersAndSaysWhenNothingMatches() async {
        network.answer(BrasilAPI.banks, with: Self.banks)
        let (viewModel, engine) = make()
        await engine.sync()
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }
        #expect(await eventually { (viewModel.values?.banks ?? []).count == 2 })

        viewModel.query = "itau"
        #expect(viewModel.content == .banks((viewModel.values?.banks ?? []).filter { $0.code == 341 }))

        viewModel.query = "nada assim"
        #expect(viewModel.content == .noMatch)
    }

    @Test func theServerFailingWithNothingShownIsUnavailable() async {
        network.fail(BrasilAPI.banks, with: NetworkResponseError.internalServerError(nil))
        let (viewModel, _) = make()
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }

        #expect(await eventually { viewModel.content == .unavailable(.server) })
    }

    @Test func aFailedRefreshWithTheListOnScreenSaysSo() async {
        network.answer(BrasilAPI.banks, with: Self.banks)
        let (viewModel, engine) = make()
        await engine.sync()
        let observing = Task { await viewModel.observe() }
        defer { observing.cancel() }
        #expect(await eventually { (viewModel.values?.banks ?? []).count == 2 })
        network.fail(BrasilAPI.banks, with: NetworkResponseError.internalServerError(nil))

        await viewModel.refresh()

        #expect(viewModel.notice == .refreshFailed(.server))
    }

    /// Two taps on "Tentar de novo" while the sync goes: the second is ignored, held by the network's gate (never a
    /// delay), and the button reads `retrying.isRunning` meanwhile.
    @Test func twoTapsOnRetryAskTheServerOnce() async {
        network.answer(BrasilAPI.banks, with: Self.banks)
        let (viewModel, _) = make()

        network.hold()
        let first = Task { await viewModel.retry() }
        await waitUntil { network.waitingCount == 1 }

        let second = Task { await viewModel.retry() }
        #expect(await holdsThroughout(timeout: .milliseconds(200)) { network.waitingCount == 1 }, "the second tap asked nothing")
        #expect(viewModel.retrying.isRunning)

        network.release()
        await first.value
        await second.value

        #expect(network.calls == [BrasilAPI.banks])
        #expect(!viewModel.retrying.isRunning)
    }
}
