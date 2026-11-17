import Foundation
import Testing
@testable import TesteApp

/// `Destination` (`Coordinator/`): where each route lives and which URL opens it.
struct DestinationTests {
    @Test func everyRouteLivesInItsTab() {
        #expect(Destination.items.tab == .items)
        #expect(Destination.item(.editor(itemID: nil)).tab == .items)
        #expect(Destination.settings.tab == .settings)
    }

    @Test func theEditorIsASheet() {
        #expect(Destination.item(.editor(itemID: nil)).presentation == .sheet)
        #expect(Destination.items.presentation == .push)
    }

    @Test func anItemURLOpensItsEditor() throws {
        let id = UUID()

        #expect(Destination(url: try #require(URL(string: "testeapp://item/\(id.uuidString)"))) == .item(.editor(itemID: id)))
        #expect(Destination(url: try #require(URL(string: "testeapp://item/new"))) == .item(.editor(itemID: nil)))
    }

    @Test func anythingElseIsNoRoute() throws {
        #expect(Destination(url: try #require(URL(string: "testeapp://item/not-an-id"))) == nil)
        #expect(Destination(url: try #require(URL(string: "testeapp://settings"))) == nil)
        #expect(Destination(url: try #require(URL(string: "https://example.com/item/new"))) == nil)
    }
}
