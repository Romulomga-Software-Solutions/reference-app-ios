import XCTest

/// The main path, end to end: create an item and see it in the list. `--uitests` starts with an empty in-memory store.
final class SmokeUITests: XCTestCase {
    /// A proxy of the app under test: any instance reaches the one `setUp` launched. Computed, because `XCUIApplication`
    /// is main-actor isolated and can't be a stored property's default value here.
    private var app: XCUIApplication { XCUIApplication() }

    override func setUp() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["--uitests", "-AppleLanguages", "(pt-BR)", "-AppleLocale", "pt_BR"]
        app.launch()
    }

    func testCreateAnItem() {
        let add = app.buttons[A11yID.itemsAdd].firstMatch
        XCTAssertTrue(add.waitForExistence(timeout: 10))
        add.tap()

        let title = app.textFields[A11yID.itemTitle]
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        title.tap()
        title.typeText("Comprar pão")
        app.buttons[A11yID.itemSave].tap()

        XCTAssertTrue(app.buttons[A11yID.row("Comprar pão")].waitForExistence(timeout: 5))
    }
}
