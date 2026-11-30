import Foundation
import Testing

/// Every path the docs cite between backticks exists (DECISOES 52). A file that moves or a folder renamed by a split
/// leaves the doc pointing at nothing, and the Claude Code reads the doc as true: `ios/textos.md` survived the split
/// into two repositories for two days. It fails here, with the doc and the path.
struct DocumentedPathsTests {
    /// The repository's root: the parent of `App`.
    private static let root = Roots.app.deletingLastPathComponent()

    /// What a cited path may be relative to: the root, `App/`, `App/Sources/` (the rules say `Features/…`) and the rules'
    /// folder (a rule cites another by its name).
    private static let bases = ["", "App/", "App/Sources/", ".claude/rules/"]

    /// Only paths that start at one of this repository's folders are checked. `ARQUITETURA.md` is the same text in the
    /// Android twin and cites its paths (`app/`, `gradle/`, `data/`, lower case): those are not this repository's.
    private static let checkedRoots = [
        "App/", "Tools/", "Scripts/", "fastlane/", ".claude/", ".github/", "Sources/", "Tests/", "UITests/", "Shared/",
        "Resources/", "Features/", "Data/", "Domain/", "Navigation/", "DesignSystem/", "Services/"
    ]

    /// Out of git on purpose: the owner's machine has them, a clone and the CI do not.
    private static let outOfGit: Set<String> = ["App/Resources/GoogleService-Info.plist", "fastlane/.env"]

    @Test func everyCitedPathExists() throws {
        let docs = try Self.docs()
        #expect(docs.count > 10, "the docs were not found: did the root change?")

        let missing = docs.sorted { $0.key < $1.key }.flatMap { doc, text in
            Self.cited(in: text).filter { !Self.exists($0, in: Self.root) }.map { "\(doc): `\($0)`" }
        }

        #expect(missing.isEmpty, "fix the path in the doc (or the doc, if the file is gone): \(missing)")
    }

    /// The rule catches a stale path and a renamed folder, and leaves alone what is not a path of this repository:
    /// a pattern, a placeholder, a machine path, the Android twin's paths, a type cited without `.swift`.
    @Test func theRuleCatchesAStalePath() throws {
        let doc = """
        Modelo: `Features/Holidays/HolidaysView.swift`; ver `ios/textos.md` e `.claude/rules/textos.md`.
        O erro é o `Domain/Server/ServerFailure`. Planted: `App/Sources/Planted/Gone.swift`, `Scripts/gone.sh`,
        `App/sources/Features/Holidays/` (the case is wrong; the Mac's disk would take it).
        Fora: `Data/<Assunto>/Store+<Assunto>.swift`, `Features/**/*View.swift`, `~/Library/Caches/x`, `app/src/main/`,
        `gradle/libs.versions.toml`, `App/Resources/GoogleService-Info.plist`, `https://github.com/x/y.md`.
        """

        let missing = Self.cited(in: doc).filter { !Self.exists($0, in: Self.root) }

        #expect(missing == ["ios/textos.md", "App/Sources/Planted/Gone.swift", "Scripts/gone.sh", "App/sources/Features/Holidays/"])
    }

    // MARK: - Reading the docs

    /// The docs the Claude Code and a newcomer read: the two of the pattern, the README, the rules and the skills.
    private static func docs() throws -> [String: String] {
        let fileManager = FileManager.default
        var paths = ["CLAUDE.md", "ARQUITETURA.md", "README.md"]
        let rules = try fileManager.contentsOfDirectory(atPath: root.appending(path: ".claude/rules").path())
        paths += rules.filter { $0.hasSuffix(".md") }.map { ".claude/rules/\($0)" }

        let skills = try fileManager.contentsOfDirectory(atPath: root.appending(path: ".claude/skills").path())
        paths += skills.map { ".claude/skills/\($0)/SKILL.md" }.filter { fileManager.fileExists(atPath: root.appending(path: $0).path()) }

        var texts: [String: String] = [:]
        for path in paths {
            texts[path] = try String(contentsOf: root.appending(path: path), encoding: .utf8)
        }
        return texts
    }

    /// The paths cited between backticks: with a `/`, starting at a folder of this repository or naming a `.md`, and
    /// not a pattern (`*`, `<…>`, `{…}`), an ellipsis, a command, a URL nor a machine path (`~`, `/`, `$`).
    private static func cited(in text: String) -> [String] {
        let spans = text.matches(of: #/`([^`\n]+)`/#).map { String($0.output.1).trimmingCharacters(in: .whitespaces) }

        return spans.filter { span in
            guard span.contains("/"), !span.hasPrefix("/"), !span.contains("://") else { return false }
            guard !span.contains(where: { "<>*…{}$~ ()".contains($0) }) else { return false }

            return checkedRoots.contains(where: span.hasPrefix) || span.hasSuffix(".md")
        }
    }

    /// From any base; a type cited by its path (`Domain/Server/ServerFailure`) is its `.swift` file.
    private static func exists(_ path: String, in root: URL) -> Bool {
        if outOfGit.contains(path) { return true }

        return bases.contains { base in
            [path, path + ".swift"].contains { existsWithItsCase(base + $0, in: root) }
        }
    }

    /// Name by name, as the Android twin's `DocumentedPathsTest`: the Mac's disk does not tell `Sources/` from
    /// `sources/`, so `fileExists` would take a path with the wrong case as true.
    private static func existsWithItsCase(_ path: String, in root: URL) -> Bool {
        var folder = root

        for name in path.split(separator: "/").map(String.init) {
            guard let names = try? FileManager.default.contentsOfDirectory(atPath: folder.path()), names.contains(name) else {
                return false
            }
            folder = folder.appending(path: name)
        }

        return true
    }
}
