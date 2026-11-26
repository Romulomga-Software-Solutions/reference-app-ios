import Foundation
import Harmonize
import HarmonizeSemantics
import Testing

/// The rules about doubles and files (`.claude/rules/ios/`: dados, testes, ui).
@Suite(.serialized) struct DoubleAndFileRules {

    // MARK: - Doubles

    /// A double's methods run off the main actor (the protocol is not `@MainActor`), so its state sits behind a lock
    /// (`OSAllocatedUnfairLock`, or a property wrapper over one).
    @Test func doublesOffTheMainActorLockTheirState() {
        // Only the doubles' files are parsed: the whole app would cost seconds this rule does not need.
        let files = Self.appFiles(endingWith: "Mock.swift") + Self.files(under: Roots.tests.appending(path: "Mocks"))
        let doubles = files.compactMap { try? String(contentsOf: $0, encoding: .utf8) }
            .flatMap { Harmonize.on(source: $0).classes(includeNested: false) }
            .withNameEndingWith("Mock", "Spy")
            .filter { !$0.attributes.map(\.name).contains("MainActor") }

        let unlocked = doubles.flatMap { double in
            double.variables.filter { variable in
                variable.isStored && !variable.modifiers.contains(.static) && !variable.isConstant
                    && !variable.attributes.map(\.name).contains(where: { $0.hasSuffix("Locked") })
            }
        }

        unlocked.assertEmpty(rule: Rule(
            id: "doubles off the main actor lock their state",
            description: "A double that is not `@MainActor` keeps no plain `var`: its state is a `let` lock (`OSAllocatedUnfairLock`).",
            rationale: "The double's methods run off the main actor: a plain `var` is a data race the test may not show.",
            fixHint: "Keep the state in `let state = OSAllocatedUnfairLock(initialState: State())` and read and write it with `withLock`.",
            badExample: "var calls = 0",
            goodExample: "let calls = OSAllocatedUnfairLock(initialState: 0)"
        ))
    }

    @Test func doublesInTheAppAreDebugOnly() {
        let offenders = Self.appFiles(endingWith: "Mock.swift").filter { url in
            let firstDeclaration = #"(?m)^(@\w+\s+)*(final class|class|struct|actor|enum)\s"#
            guard let text = try? String(contentsOf: url, encoding: .utf8),
                  let declaration = text.range(of: firstDeclaration, options: .regularExpression) else { return false }
            return !text[..<declaration.lowerBound].contains("#if DEBUG")
        }

        Self.record(offenders.map(\.lastPathComponent), rule: "doubles in the app are DEBUG only",
                    fix: "Wrap the whole double in `#if DEBUG … #endif` (a fixture the skeleton draws in Release stays outside).")
    }

    // MARK: - Files

    @Test func noScreenIsSplitIntoPreviewOrPieceFiles() {
        let offenders = Self.appFiles(endingWith: ".swift")
            .map(\.lastPathComponent)
            .filter { $0.contains("+Previews") || $0.contains("Pieces") }

        Self.record(offenders, rule: "one screen, one file",
                    fix: "Keep the previews and the subviews `private` in `<Tela>View.swift` (`// swiftlint:disable file_length` with the reason).")
    }

    @Test func everyLintDisableHasAReason() {
        Self.record(Self.disablesWithoutReason(in: Roots.sources), rule: "every lint disable has a reason",
                    fix: "Write why next to the `swiftlint:disable` (same line, after the rule) or in a comment on one of the 3 lines above.")
    }

    @Test func theDisableRuleCatchesOneWithoutReason() throws {
        let root = try Self.plant([
            "Features/A/AView.swift": "let x = 1\n// swiftlint:disable:next force_cast\nlet y = z as! Int\n",
            "Features/B/BView.swift": "// The SDK hands a non-Sendable delegate on the main queue.\n"
                + "// swiftlint:disable:next force_cast\nlet y = z as! Int\n"
                + "let w = v as! Int // swiftlint:disable:this force_cast — the cell type is registered above\n"
        ])
        defer { try? FileManager.default.removeItem(at: root) }

        #expect(Self.disablesWithoutReason(in: root) == ["Features/A/AView.swift:2"])
    }

    static func disablesWithoutReason(in root: URL) -> [String] {
        let paths = (try? FileManager.default.subpathsOfDirectory(atPath: root.path())) ?? []
        var found: [String] = []

        for path in paths.sorted() where path.hasSuffix(".swift") {
            guard let lines = try? String(contentsOf: root.appending(path: path), encoding: .utf8).components(separatedBy: "\n") else { continue }

            for (index, line) in lines.enumerated() where line.contains("swiftlint:disable") {
                guard let match = line.firstMatch(of: /swiftlint:disable(?::next|:this|:previous)?((?: [a-z_]+)+)(.*)$/) else { continue }
                let after = String(match.output.2).trimmingCharacters(in: CharacterSet(charactersIn: " :-—()"))
                let before = line[..<match.range.lowerBound].replacingOccurrences(of: "//", with: "").trimmingCharacters(in: .whitespaces)
                let commentAbove = lines[max(0, index - 3)..<index].contains {
                    let code = $0.trimmingCharacters(in: .whitespaces)
                    return code.hasPrefix("//") && !code.contains("swiftlint:")
                }
                let reasonOnTheLine = !after.isEmpty || (line.contains(":this") && before.contains("//"))

                if !reasonOnTheLine && !commentAbove {
                    found.append("\(path):\(index + 1)")
                }
            }
        }

        return found
    }

    // MARK: - Helpers

    static func files(under root: URL) -> [URL] {
        let paths = (try? FileManager.default.subpathsOfDirectory(atPath: root.path())) ?? []
        return paths.filter { $0.hasSuffix(".swift") }.sorted().map { root.appending(path: $0) }
    }

    static func plant(_ files: [String: String]) throws -> URL {
        let root = FileManager.default.temporaryDirectory.appending(path: "DoubleAndFileRules-\(UUID().uuidString)")
        for (path, text) in files {
            let file = root.appending(path: path)
            try FileManager.default.createDirectory(at: file.deletingLastPathComponent(), withIntermediateDirectories: true)
            try text.write(to: file, atomically: true, encoding: .utf8)
        }
        return root
    }

    static func appFiles(endingWith suffix: String) -> [URL] {
        let root = Roots.sources
        let paths = (try? FileManager.default.subpathsOfDirectory(atPath: root.path())) ?? []
        return paths.filter { $0.hasSuffix(suffix) }.sorted().map { root.appending(path: $0) }
    }

    static func record(_ offenders: [String], rule: String, fix: String, sourceLocation: SourceLocation = #_sourceLocation) {
        for offender in offenders {
            Issue.record(Comment(rawValue: "[\(rule)] \(offender)\nHOW TO FIX: \(fix)"), sourceLocation: sourceLocation)
        }
    }
}
