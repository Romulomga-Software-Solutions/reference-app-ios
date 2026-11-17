// Accessibility identifiers shared by the app and its UI tests (compiled in both targets).

enum A11yID {
    static let tabItems = "tab.items"
    static let tabSettings = "tab.settings"

    static let itemsAdd = "items.add"
    static let itemTitle = "item.title"
    static let itemSave = "item.save"

    static func row(_ name: String) -> String { "row.\(name)" }
}
