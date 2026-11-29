import XCTest

/// The items' whole path, end to end: create, edit, delete, and copy from another item (a route that hands a value
/// back, DECISOES 49). `--uitests` starts with an empty in-memory store, so each test sees only what it made.
///
/// A sheet leaves the screen under it in the accessibility tree, with the same identifiers: a row is looked up among the
/// elements that can be tapped, never by `exists` alone.
final class ItemsFlowUITests: XCTestCase {
    /// A proxy of the app under test: any instance reaches the one `setUp` launched. Computed, because `XCUIApplication`
    /// is main-actor isolated and can't be a stored property's default value here.
    private var app: XCUIApplication { XCUIApplication() }

    override func setUp() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["--uitests", "-AppleLanguages", "(pt-BR)", "-AppleLocale", "pt_BR"]
        app.launch()
    }

    func testCreateEditAndDeleteAnItem() {
        create("Comprar pão")

        tapRow("Comprar pão")
        XCTAssertTrue(app.navigationBars["Editar item"].waitForExistence(timeout: 5), "an existing item opens as an edit")
        replaceTitle(with: "Comprar leite")
        app.buttons[A11yID.itemSave].tap()

        XCTAssertTrue(waitForRows("Comprar leite", count: 1))
        XCTAssertEqual(rows("Comprar pão").count, 0, "the edit replaces the title, it does not add an item")

        app.buttons[A11yID.row("Comprar leite")].swipeLeft()
        let delete = app.buttons.matching(NSPredicate(format: "label IN %@", ["Apagar", "Excluir", "Delete"])).firstMatch
        XCTAssertTrue(delete.waitForExistence(timeout: 5))
        delete.tap()

        XCTAssertTrue(app.staticTexts["Nenhum item"].waitForExistence(timeout: 5), "the list is empty again")
    }

    func testCopyFromAnotherItem() {
        create("Comprar pão")
        create("Rascunho")

        tapRow("Rascunho")
        let copy = app.buttons[A11yID.itemCopy]
        XCTAssertTrue(copy.waitForExistence(timeout: 5))
        copy.tap()

        XCTAssertTrue(app.navigationBars["Copiar de outro item"].waitForExistence(timeout: 5))
        XCTAssertTrue(waitForRows("Comprar pão", count: 1))
        XCTAssertEqual(rows("Rascunho").count, 0, "the picker leaves out the item being edited")
        tapRow("Comprar pão")

        let title = app.textFields[A11yID.itemTitle]
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        XCTAssertEqual(title.value as? String, "Comprar pão", "the picker hands the item back to the editor")
        app.buttons[A11yID.itemSave].tap()

        XCTAssertTrue(waitForRows("Comprar pão", count: 2), "the copy is saved on the edited item")
        XCTAssertEqual(rows("Rascunho").count, 0)
    }

    // MARK: - Steps

    private func create(_ name: String) {
        let add = app.buttons[A11yID.itemsAdd].firstMatch
        XCTAssertTrue(add.waitForExistence(timeout: 10))
        add.tap()

        let title = app.textFields[A11yID.itemTitle]
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        title.tap()
        title.typeText(name)
        app.buttons[A11yID.itemSave].tap()

        XCTAssertTrue(waitForRows(name, count: 1), "\(name) is in the list")
    }

    /// Taps at the end of the field, so the cursor is after the text, then deletes it and types the new one.
    private func replaceTitle(with name: String) {
        let title = app.textFields[A11yID.itemTitle]
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        title.coordinate(withNormalizedOffset: CGVector(dx: 0.95, dy: 0.5)).tap()

        let current = (title.value as? String) ?? ""
        title.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: current.count) + name)
    }

    private func tapRow(_ name: String) {
        XCTAssertTrue(waitForRows(name, count: 1))
        rows(name)[0].tap()
    }

    /// The rows named `name` that can be tapped: the screen on top, not the one under a sheet.
    private func rows(_ name: String) -> [XCUIElement] {
        app.buttons.matching(identifier: A11yID.row(name)).allElementsBoundByIndex.filter { $0.exists && $0.isHittable }
    }

    private func waitForRows(_ name: String, count: Int, timeout: TimeInterval = 5) -> Bool {
        let deadline = Date().addingTimeInterval(timeout)

        while Date() < deadline {
            if rows(name).count == count { return true }
            RunLoop.current.run(until: Date().addingTimeInterval(0.2))
        }

        return rows(name).count == count
    }
}
