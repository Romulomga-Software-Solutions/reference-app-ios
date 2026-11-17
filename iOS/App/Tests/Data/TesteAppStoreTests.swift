import CoreKitTesting
import Foundation
import Testing
@testable import TesteApp

/// `TesteAppStore` and its values stream (`Data/`): the rules every feature relies on are tested here, once.
@MainActor
struct TesteAppStoreTests {
    private let store = TesteAppStoreMock()

    @Test func itemsComeNewestFirst() {
        store.createItem(title: "Primeiro", note: "")
        store.createItem(title: "Segundo", note: "")

        #expect(store.items().map(\.title) == ["Segundo", "Primeiro"])
    }

    @Test func aFailedSaveUndoesWhatWasHalfDoneAndSaysSo() {
        store.failsSave = true

        #expect(store.createItem(title: "Comprar pão", note: "") == nil)
        #expect(store.items().isEmpty, "nothing half-made stays behind, so trying again doesn't duplicate it")
        #expect(store.notice != nil)
        #expect(store.telemetrySpy.errors == ["save"])
    }

    @Test func aSaveMadeElsewhereReachesTheValuesStream() async {
        let latest = Latest()
        let reading = Task { [store] in
            for await titles in store.values({ store.items().map(\.title) }) {
                latest.titles = titles
            }
        }
        defer { reading.cancel() }
        #expect(await eventually { latest.titles == [] })

        store.createItem(title: "Criado em outra tela", note: "")

        #expect(await eventually { latest.titles == ["Criado em outra tela"] })
    }
}

/// What the stream delivered last.
@MainActor
private final class Latest {
    var titles: [String]?
}
