import CoreKitSync
import Foundation
import SwiftData

extension StoreSubject {
    /// The banks list. The sync state and the outbox are the engine's (its `status` is followed apart).
    static let banks = StoreSubject(BankRecord.self)
}

/// The banks: what the last sync left, in business models (`Bank`) on the way out; only this file and `BanksSync` see
/// `BankRecord`.
extension ReferenceAppStore {
    // MARK: - Lookups

    /// Every bank, as the search shows them (`BankSearch`).
    func banks(matching query: String = "") -> [Bank] {
        let banks = ((try? context.fetch(FetchDescriptor<BankRecord>())) ?? []).map(\.bank)

        return BankSearch.filter(banks, query: query)
    }

    // MARK: - Writes

    /// A pull of the banks and its sync state, in one save: the cursor never moves without the data. A full list
    /// removes what it does not bring, except `keeping` (records with a change waiting to go).
    @discardableResult
    func applyBanks(_ batch: PullBatch<BankDTO>, keeping: Set<String>, state: SyncState, subject: String) -> Bool {
        let records = (try? context.fetch(FetchDescriptor<BankRecord>())) ?? []
        var byID = Dictionary(records.map { ($0.ispb, $0) }, uniquingKeysWith: { first, _ in first })
        let arrived = Set(batch.records.map(\.entityID))

        for record in records where batch.removed.contains(record.ispb) || (batch.shape == .fullList && !arrived.contains(record.ispb) && !keeping.contains(record.ispb)) {
            context.delete(record)
            byID[record.ispb] = nil
        }

        for dto in batch.records {
            if let record = byID[dto.ispb] {
                // Only what changed: an assignment marks the record changed even with the same value, and a sync that
                // brought nothing new would rewrite every row and wake the banks screen.
                if record.code != dto.code { record.code = dto.code }
                if record.name != dto.name { record.name = dto.name }
                if record.fullName != dto.fullName ?? dto.name { record.fullName = dto.fullName ?? dto.name }
            } else {
                context.insert(BankRecord(ispb: dto.ispb, code: dto.code, name: dto.name, fullName: dto.fullName ?? dto.name))
            }
        }

        setSyncState(state, subject: subject)

        return save()
    }

    /// The session ended (an app with an account): the banks and their sync state go, in one save.
    @discardableResult
    func deleteBanks(subject: String) -> Bool {
        for record in (try? context.fetch(FetchDescriptor<BankRecord>())) ?? [] {
            context.delete(record)
        }

        setSyncState(SyncState(), subject: subject)

        return save()
    }
}

extension BankRecord {
    var bank: Bank {
        Bank(id: ispb, code: code, name: name, fullName: fullName)
    }
}
