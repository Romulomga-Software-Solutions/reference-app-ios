// Accessibility identifiers shared by the app and its UI tests (compiled in both targets).

enum A11yID {
    static let tabItems = "tab.items"
    static let tabSettings = "tab.settings"
    static let tabHolidays = "tab.holidays"
    static let tabBanks = "tab.banks"

    static let holidaysPreviousYear = "holidays.previousYear"
    static let holidaysNextYear = "holidays.nextYear"
    static let banksStatus = "banks.status"
    static let retry = "retry"

    static let itemsAdd = "items.add"
    static let itemTitle = "item.title"
    static let itemSave = "item.save"
    static let itemCopy = "item.copy"

    static func row(_ name: String) -> String { "row.\(name)" }
}
