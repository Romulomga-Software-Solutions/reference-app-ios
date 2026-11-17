import Foundation

/// What makes an item's title acceptable. An example of a rule that only computes: it lives here, with its test, and
/// the screens call it.
public enum ItemTitle {
    public static let maxLength = 80

    /// The title as saved: no spaces around it.
    public static func normalized(_ text: String) -> String {
        text.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    public static func isValid(_ text: String) -> Bool {
        let title = normalized(text)
        return !title.isEmpty && title.count <= maxLength
    }
}
