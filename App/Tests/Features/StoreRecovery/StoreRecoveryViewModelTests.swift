@testable import ReferenceApp
import Testing

/// `StoreRecoveryViewModel` (`Features/StoreRecovery/`).
@MainActor
struct StoreRecoveryViewModelTests {
    @Test func nothingIsSaidBeforeTheFirstCheck() {
        let viewModel = StoreRecoveryViewModel(isReachable: { true })

        #expect(viewModel.checkMessage == nil)
    }

    @Test func eachCheckAsksAgainAndSaysWhatItFound() {
        var reachable = false
        let viewModel = StoreRecoveryViewModel(isReachable: { reachable })

        viewModel.checkAgain()
        #expect(viewModel.isFileReachable == false)
        #expect(viewModel.checkMessage != nil)

        reachable = true
        viewModel.checkAgain()
        #expect(viewModel.isFileReachable == true)
        #expect(viewModel.checkMessage != nil)
    }
}
