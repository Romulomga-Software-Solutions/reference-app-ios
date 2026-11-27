import CoreKitSync
import Foundation
import Testing
@testable import ReferenceApp

/// How long a banks sync holds the main thread (`applyBanks` runs there, inside the engine). Measured on 18/11 in the
/// simulator, in-memory, for 5,000 banks: about 230 ms for the first sync and 50 ms for one that brought nothing new.
/// The limits leave room for a slower machine; going past them is the sign to move the subject's writes to a
/// `ModelActor` (decision 30), not to raise the limit.
@MainActor
struct StoreBanksPerformanceTests {
    private let store = ReferenceAppStoreMock()
    private let clock = ContinuousClock()

    private static let banks = (1...5_000).map {
        BankDTO(ispb: String($0), code: $0, name: "Banco \($0)", fullName: "Banco \($0) S.A.")
    }

    private func apply(_ banks: [BankDTO]) -> Duration {
        clock.measure {
            store.applyBanks(PullBatch(records: banks, cursor: nil, shape: .fullList), keeping: [], state: SyncState(), subject: "banks")
        }
    }

    @Test func aSyncOfFiveThousandBanksStaysUnderTheLimit() {
        #expect(apply(Self.banks) < .seconds(1), "the first sync, everything inserted")
        #expect(apply(Self.banks) < .milliseconds(250), "a sync that brought nothing new writes nothing")
    }
}
