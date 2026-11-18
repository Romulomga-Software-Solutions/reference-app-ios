import CoreKitTesting
import Foundation
import Testing
@testable import ReferenceApp

/// `StoreOpeningViewModel` (`Features/StoreOpening/`): the message waits a moment, so a quick launch shows nothing.
@MainActor
struct StoreOpeningViewModelTests {
    @Test func theMessageShowsAfterTheDelay() async {
        let viewModel = StoreOpeningViewModel(delay: .zero)
        #expect(!viewModel.showsMessage)

        await viewModel.wait()

        #expect(viewModel.showsMessage)
    }

    @Test func aScreenThatLeftFirstNeverShowsIt() async {
        let viewModel = StoreOpeningViewModel(delay: .seconds(60))
        let waiting = Task { await viewModel.wait() }

        waiting.cancel()
        await waiting.value

        #expect(!viewModel.showsMessage)
    }
}
