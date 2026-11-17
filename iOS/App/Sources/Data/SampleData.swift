import Foundation

#if DEBUG
/// Fictitious data for `--seed` and the previews: never a real person's data.
@MainActor
enum SampleData {
    static func seedIfEmpty(_ store: TesteAppStore) {
        guard store.items().isEmpty else { return }

        store.createItem(title: "Exemplo de item", note: "Criado pelo --seed")
        store.createItem(title: "Outro exemplo", note: "")
    }
}
#endif
