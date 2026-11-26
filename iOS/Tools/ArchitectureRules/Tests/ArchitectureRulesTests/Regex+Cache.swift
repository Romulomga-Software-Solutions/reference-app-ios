import Foundation
import os

/// Compiles each pattern once for the whole run: the rules ask the same patterns across thousands of lines, and
/// `range(of:options: .regularExpression)` compiles the pattern again on every call.
enum CachedRegex {
    private static let cache = OSAllocatedUnfairLock(initialState: [String: NSRegularExpression]())

    static func matches(_ pattern: String, in text: String) -> Bool {
        let regex = cache.withLock { compiled -> NSRegularExpression? in
            if let cached = compiled[pattern] { return cached }
            let fresh = try? NSRegularExpression(pattern: pattern)
            compiled[pattern] = fresh
            return fresh
        }

        // A pattern `NSRegularExpression` refuses (an unescaped `}`) still works the way the rule was written.
        guard let regex else { return text.range(of: pattern, options: .regularExpression) != nil }

        return regex.firstMatch(in: text, range: NSRange(text.startIndex..., in: text)) != nil
    }
}

extension String {
    /// `true` when `pattern` (a regular expression) matches somewhere in the string.
    func matches(_ pattern: String) -> Bool {
        CachedRegex.matches(pattern, in: self)
    }
}
