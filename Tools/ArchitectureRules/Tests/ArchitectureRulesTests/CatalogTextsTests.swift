import Foundation
import Testing

/// Every text a screen draws is in the String Catalog (DECISOES 55). `xcodebuild` never writes the catalog (only a
/// build inside Xcode does), and the Claude Code never builds there: the item picker's three texts stayed out of it for
/// a day. It fails here with the file and the text, and the fix is the entry in `Localizable.xcstrings`.
///
/// Read: the first literal of a drawing call (`Text`, `Button`, `Label`, `TextField`, `SecureField`, `Toggle`,
/// `navigationTitle`, `ProgressView`) and a `title:` or `message:` literal (`DSEmptyState`, `DSLoadingState`). Left out:
/// `#if DEBUG` (previews and sample data), comments, and a literal with interpolation (its key is `%@`/`%lld`).
struct CatalogTextsTests {
    @Test func everyDrawnTextIsInTheCatalog() throws {
        let catalog = try Self.catalogKeys(at: Roots.app.appending(path: "Resources/Localizable.xcstrings"))
        #expect(catalog.count > 20, "the catalog was not read: did its path change?")

        let missing = try Self.sources(in: Roots.sources).sorted { $0.key < $1.key }.flatMap { path, text in
            Self.drawnTexts(in: text).filter { !catalog.contains($0) }.map { "\(path): \"\($0)\"" }
        }

        #expect(missing.isEmpty, "add them to App/Resources/Localizable.xcstrings (or build once in Xcode): \(missing)")
    }

    /// The rule catches a text missing from the catalog and leaves alone a preview, a comment and an interpolation.
    @Test func theRuleCatchesATextOutOfTheCatalog() {
        let screen = """
        Text("Itens")
        Button("Copiar de outro item") { copy() }
        DSEmptyState(systemImage: Symbol.noItems, title: "Nenhum outro item", message: "Crie mais um item para copiar dele.")
        // Text("Só num comentário")
        Text("Feriados de \\(String(year))")
        #if DEBUG
        #Preview { Text("Só no preview") }
        #endif
        """

        let missing = Self.drawnTexts(in: screen).filter { !["Itens"].contains($0) }

        #expect(missing == ["Copiar de outro item", "Nenhum outro item", "Crie mais um item para copiar dele."])
    }

    // MARK: - Reading

    private static func catalogKeys(at url: URL) throws -> Set<String> {
        let json = try JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any]
        let strings = try #require(json?["strings"] as? [String: Any], "no \"strings\" in the catalog")

        return Set(strings.keys)
    }

    private static func sources(in folder: URL) throws -> [String: String] {
        let files = try #require(FileManager.default.subpaths(atPath: folder.path())).filter { $0.hasSuffix(".swift") }
        var texts: [String: String] = [:]

        for file in files {
            texts[file] = try String(contentsOf: folder.appending(path: file), encoding: .utf8)
        }

        return texts
    }

    /// The literals a screen draws, in the order they appear.
    static func drawnTexts(in source: String) -> [String] {
        let code = source
            .replacing(#/(?ms)^\s*#if DEBUG\b.*?^\s*#endif/#, with: "")
            .replacing(#/(?m)//.*$/#, with: "")

        let calls = #/(?:\bText|\bButton|\bLabel|\bTextField|\bSecureField|\bToggle|\.navigationTitle|\bProgressView)\(\s*"((?:[^"\\]|\\.)*)"/#
        let labelled = #/\b(?:title|message):\s*"((?:[^"\\]|\\.)*)"/#

        let found = code.matches(of: calls).map { ($0.range.lowerBound, String($0.output.1)) }
            + code.matches(of: labelled).map { ($0.range.lowerBound, String($0.output.1)) }

        return found.sorted { $0.0 < $1.0 }.map(\.1).filter { !$0.contains("\\(") }
    }
}
