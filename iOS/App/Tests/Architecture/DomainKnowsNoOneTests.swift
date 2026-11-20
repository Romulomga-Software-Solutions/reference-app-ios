import Foundation
import Testing

/// "The Domain/ knows no one": a type the app declares outside `Domain/` (a route, a screen's type, a service, a
/// repository) never appears in `Domain/`'s code. Comments, string literals and `#if DEBUG` branches are left out.
struct DomainKnowsNoOneTests {
    /// `iOS/App/Sources`, from this file's place in `iOS/App/Tests/Architecture/`.
    private let sources = URL(filePath: #filePath)
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .appending(path: "Sources")

    @Test func theDomainCitesNoTypeFromAnotherLayer() throws {
        let files = try Self.sources(in: sources)

        let found = Self.violations(in: files)

        #expect(files.keys.contains { $0.hasPrefix("Domain/") }, "no Domain/ found: the path changed")
        #expect(found.isEmpty, Comment(rawValue: "\n" + found.joined(separator: "\n")))
    }

    /// The rule catches a route, a navigation type and a service named in the domain, and leaves alone a domain type, a
    /// comment and a string that name them.
    @Test func theRuleCatchesATypeFromAnotherLayer() {
        let files = [
            "Features/Home/HomeViewModel.swift": "enum HomeRoute: Equatable {}\n",
            "Navigation/DeepLinkParser.swift": "extension CreditTool {}\nenum DeepLink {}\n",
            "Services/Web/HomerLinks.swift": "enum HomerLinks {}\n",
            "Data/Chat/PayloadDTO.swift": "struct PayloadDTO {\n    struct Item: Codable {}\n}\n",
            "Domain/Solutions/CreditTool.swift": "enum CreditTool {}\n",
            "Domain/Solutions/Catalog.swift": """
            func route() -> HomeRoute { .web(url) }
            let tool: CreditTool
            /// Drawn by `HomerLinks`.
            let text = "HomerLinks"
            let link: DeepLink
            func isNearEnd<Item: Identifiable>(_ items: [Item]) -> Bool { true }
            """
        ]

        let found = Self.violations(in: files)

        #expect(found == [
            "Domain/Solutions/Catalog.swift:1: HomeRoute",
            "Domain/Solutions/Catalog.swift:5: DeepLink"
        ])
    }

    // MARK: - Reading the sources

    private static func sources(in folder: URL) throws -> [String: String] {
        let files = try #require(FileManager.default.subpaths(atPath: folder.path())).filter { $0.hasSuffix(".swift") }
        var texts: [String: String] = [:]

        for file in files {
            texts[file] = try String(contentsOf: folder.appending(path: file), encoding: .utf8)
        }

        return texts
    }

    /// "path:line: Type" for each type declared outside `Domain/` and cited in a `Domain/` file.
    static func violations(in files: [String: String]) -> [String] {
        // Top-level types only: a type nested in another (a DTO's `Item`) is never cited by a name of its own.
        let declaration = /^(?:@\w+\s+)*(?:(?:public|internal|fileprivate|private|final|nonisolated)\s+)*(?:struct|enum|class|actor|protocol|typealias)\s+([A-Z]\w*)/
        let domain = files.filter { $0.key.hasPrefix("Domain/") }

        var domainTypes: Set<String> = []
        for text in domain.values {
            for line in code(of: text) {
                if let match = line.firstMatch(of: declaration) { domainTypes.insert(String(match.output.1)) }
            }
        }

        var outsideTypes: Set<String> = []
        for (path, text) in files where !path.hasPrefix("Domain/") {
            for line in code(of: text) {
                if let match = line.firstMatch(of: declaration) { outsideTypes.insert(String(match.output.1)) }
            }
        }

        let foreign = outsideTypes.subtracting(domainTypes)
        var found: [String] = []

        for (path, text) in domain.sorted(by: { $0.key < $1.key }) {
            for (index, line) in code(of: text).enumerated() {
                let words = Set(line.matches(of: /\b[A-Z]\w*\b/).map { String($0.output) })

                for type in words.intersection(foreign).sorted() {
                    found.append("\(path):\(index + 1): \(type)")
                }
            }
        }

        return found
    }

    /// The file's lines with comments, string literals and `#if DEBUG` branches blanked, line numbers kept.
    private static func code(of text: String) -> [String] {
        var lines: [String] = []
        var inDebug = 0
        var inString = false

        for raw in text.components(separatedBy: "\n") {
            let trimmed = raw.trimmingCharacters(in: .whitespaces)

            if trimmed.hasPrefix("#if DEBUG") { inDebug += 1 }

            if inDebug > 0 {
                if trimmed.hasPrefix("#endif") || trimmed.hasPrefix("#else") { inDebug -= 1 }
                lines.append("")
                continue
            }

            var line = raw

            if line.components(separatedBy: "\"\"\"").count % 2 == 0 {
                inString.toggle()
                lines.append("")
                continue
            }

            if inString {
                lines.append("")
                continue
            }

            line = line.replacing(/"(?:[^"\\]|\\.)*"/, with: "\"\"")
            if let comment = line.firstRange(of: "//") { line = String(line[..<comment.lowerBound]) }
            lines.append(line)
        }

        return lines
    }
}
