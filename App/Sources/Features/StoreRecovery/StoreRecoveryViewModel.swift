import Foundation
import Observation

/// The store's recovery screen: the check the person can ask for, and what it found. The root builds it with
/// `StoreFactory.isReachable`; the screen only shows the result.
@MainActor
@Observable
final class StoreRecoveryViewModel {
    @ObservationIgnored private let isReachable: () -> Bool

    /// Nil until the first check.
    private(set) var isFileReachable: Bool?

    init(isReachable: @escaping () -> Bool) {
        self.isReachable = isReachable
    }

    /// What the last check found, or nil before the first one.
    var checkMessage: LocalizedStringResource? {
        guard let isFileReachable else { return nil }

        return isFileReachable
            ? "O arquivo está acessível. Feche e abra o app para tentar de novo."
            : "O arquivo ainda não está acessível."
    }

    func checkAgain() {
        isFileReachable = isReachable()
    }
}
