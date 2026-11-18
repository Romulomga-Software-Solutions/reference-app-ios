import Foundation
import Testing
@testable import ReferenceApp

/// `Destination` (`Navigation/`): where each route lives and which URL opens it.
struct DestinationTests {
    @Test func everyRouteLivesInItsTab() {
        #expect(Destination.items.tab == .items)
        #expect(Destination.itemEditor(itemID: nil).tab == .items)
        #expect(Destination.settings.tab == .settings)
    }

    @Test func theEditorIsASheet() {
        #expect(Destination.itemEditor(itemID: nil).presentation == .sheet)
        #expect(Destination.items.presentation == .push)
    }

    @Test func anItemURLOpensItsEditor() throws {
        let id = UUID()

        #expect(Destination(url: try #require(URL(string: "referenceapp://item/\(id.uuidString)"))) == .itemEditor(itemID: id))
        #expect(Destination(url: try #require(URL(string: "referenceapp://item/new"))) == .itemEditor(itemID: nil))
    }

    @Test func anythingElseIsNoRoute() throws {
        #expect(Destination(url: try #require(URL(string: "referenceapp://item/not-an-id"))) == nil)
        #expect(Destination(url: try #require(URL(string: "referenceapp://settings"))) == nil)
        #expect(Destination(url: try #require(URL(string: "https://example.com/item/new"))) == nil)
    }
}
