import Foundation

/// What makes an item's title acceptable. A domain rule: it only computes (value in, value out), lives here with its
/// test, and the store and the screens call it.
enum ItemTitle {
    static let maxLength = 80

    /// The title as saved: no spaces around it.
    static func normalized(_ text: String) -> String {
        text.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    static func isValid(_ text: String) -> Bool {
        let title = normalized(text)
        return !title.isEmpty && title.count <= maxLength
    }
}
