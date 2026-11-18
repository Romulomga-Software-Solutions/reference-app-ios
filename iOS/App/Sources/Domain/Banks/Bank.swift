import Foundation

/// A bank of the Brazilian payment system (the BCB's list), as the screens show it.
struct Bank: Identifiable, Equatable, Sendable {
    /// The ISPB: every bank has one, unlike `code`.
    let id: String

    /// The three-digit code people know ("001"); a few institutions have none.
    let code: Int?

    let name: String

    let fullName: String

    /// "001", or nothing for a bank without a code.
    var formattedCode: String? {
        code.map { String(format: "%03d", $0) }
    }
}

/// Which banks a search shows: by name or full name, ignoring case and accents, or by code ("1", "001", "0").
enum BankSearch {
    static func matches(_ bank: Bank, query: String) -> Bool {
        let query = query.trimmingCharacters(in: .whitespaces)

        guard !query.isEmpty else { return true }

        if query.allSatisfy(\.isNumber), let code = bank.formattedCode {
            return code.hasPrefix(query) || code.hasPrefix(String(repeating: "0", count: max(0, 3 - query.count)) + query)
        }

        return [bank.name, bank.fullName].contains { $0.range(of: query, options: [.caseInsensitive, .diacriticInsensitive]) != nil }
    }

    /// The banks that match, by code (the ones without a code last), then by name.
    static func filter(_ banks: [Bank], query: String) -> [Bank] {
        banks
            .filter { matches($0, query: query) }
            .sorted { ($0.code ?? .max, $0.name) < ($1.code ?? .max, $1.name) }
    }
}
