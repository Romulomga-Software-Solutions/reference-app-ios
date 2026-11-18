/// Every SF Symbol the app shows, named by what it means, not by how it looks: a screen asks for `Symbol.add`, and
/// changing the app's "add" icon is one line here. A wrong name shows nothing and breaks nothing, so `SymbolTests`
/// checks that each one exists. The architecture test keeps literal names out of every other file.
enum Symbol {
    static let itemsTab = "tray.full.fill"
    static let settingsTab = "gearshape.fill"
    static let add = "plus"
    static let noItems = "tray"
    static let storeUnavailable = "externaldrive.badge.exclamationmark"
    static let retry = "arrow.clockwise"
    static let holidaysTab = "calendar"
    static let banksTab = "building.columns.fill"
    static let previous = "chevron.left"
    static let next = "chevron.right"
    static let offline = "wifi.slash"
    static let noHolidays = "calendar.badge.exclamationmark"
    static let search = "magnifyingglass"
    static let missingItem = "questionmark.square.dashed"

    /// Every name above, for the test.
    static let all = [itemsTab, settingsTab, add, noItems, storeUnavailable, retry, holidaysTab, banksTab, previous, next, offline, noHolidays, search, missingItem]
}
