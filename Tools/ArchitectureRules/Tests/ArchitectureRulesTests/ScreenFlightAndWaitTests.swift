import Foundation
import Testing

/// Two rules that read a whole function or the tests, so they live outside `ArchitectureCheck`'s line rules:
/// every "Tentar de novo" and pull to refresh of a view model runs in a `SingleFlight`, and no test waits a fixed time.
struct ScreenFlightAndWaitTests {
    /// `App/`, from this file's place in `App/Tests/Architecture/`.
    private static let app = Roots.app

    // MARK: - "Tentar de novo" in a SingleFlight

    /// A view model's `retry…()` and `refresh…()` run inside a `SingleFlight` (`retrying.run { … }`), or hand over to
    /// one that does, and the button reads `isRunning`: a second tap or pull while the read goes is ignored. By name
    /// prefix, not only `retry()`: in the Homer four screens' "Tentar de novo" called `refresh()`, `retryHistory()` or
    /// `retryHeader()` and went through unlocked (audit, 21/11).
    @Test func everyRetryRunsInASingleFlight() throws {
        let found = try Self.retryViolations(in: Self.app.appending(path: "Sources"))

        #expect(found.isEmpty, Comment(rawValue: "\n" + found.joined(separator: "\n")))
    }

    @Test func theRetryRuleCatchesARetryOutsideAFlight() throws {
        let root = try Self.plant([
            "Features/A/AViewModel.swift": "func retry() async {\n    await repository.refresh()\n}\n",
            "Features/Fine/FineViewModel.swift": "func retry() async {\n    await retrying.run { await repository.refresh() }\n}\n",
            "Features/Search/SearchViewModel.swift": "func retry() {\n    submit()\n}\n",
            "Features/B/BViewModel.swift": "func retryHistory() async {\n    await repository.refreshHistory()\n}\n"
                + "func refresh() async {\n    await repository.refresh()\n}\n",
            "Features/C/CViewModel.swift": "func retry() async {\n    await refresh()\n}\n"
                + "func refresh() async {\n    await retrying.run { await repository.refresh() }\n}\n"
        ])
        defer { try? FileManager.default.removeItem(at: root) }

        let found = try Self.retryViolations(in: root)

        #expect(found == [
            "Features/A/AViewModel.swift:1: retry() runs outside a SingleFlight",
            "Features/B/BViewModel.swift:1: retryHistory() runs outside a SingleFlight",
            "Features/B/BViewModel.swift:4: refresh() runs outside a SingleFlight"
        ])
    }

    static func retryViolations(in root: URL) throws -> [String] {
        var found: [String] = []

        for path in try swiftPaths(in: root) where path.hasPrefix("Features/") && path.hasSuffix("ViewModel.swift") {
            let text = ArchitectureTests.withoutDebugCode(try String(contentsOf: root.appending(path: path), encoding: .utf8))
            let lines = text.components(separatedBy: "\n")

            for (index, line) in lines.enumerated() {
                guard let name = line.firstMatch(of: #/\bfunc\s+((?:retry|refresh)\w*)\([^)]*\)\s+async\b/#)?.output.1 else { continue }
                var depth = braces(line)
                var body = ""
                var next = index + 1
                while depth > 0, next < lines.count {
                    depth += braces(lines[next])
                    body += lines[next] + "\n"
                    next += 1
                }

                // Inside a flight, or handing over to the view model's own retry or refresh (which is in one).
                let inAFlight = body.range(of: #"\w+\.run\s*[({]"#, options: .regularExpression) != nil
                let delegates = body.trimmingCharacters(in: .whitespacesAndNewlines)
                    .components(separatedBy: "\n")
                    .filter { !$0.trimmingCharacters(in: .whitespaces).hasPrefix("//") }
                    .allSatisfy { $0.range(of: #"^\s*(}|await\s+(retry|refresh)\w*\(\)\s*)$"#, options: .regularExpression) != nil }
                if !inAFlight, !delegates {
                    found.append("\(path):\(index + 1): \(name)() runs outside a SingleFlight")
                }
            }
        }

        return found.sorted()
    }

    // MARK: - The opening asks, the flow never does

    /// A view model asks its repository to load once, when the screen opens (before the `for await`), never on each
    /// value of the flow: a cache block asks again on `.failed`, so a failure is a new value that asks again, and the
    /// screen asks the server in a loop while it stays open (the Homer's integration history, 21/11).
    @Test func noFlowAsksToLoadOnEveryValue() throws {
        let found = try Self.loadInFlowViolations(in: Self.app.appending(path: "Sources"))

        #expect(found.isEmpty, Comment(rawValue: "\n" + found.joined(separator: "\n")))
    }

    @Test func theFlowRuleCatchesALoadInsideTheLoop() throws {
        let root = try Self.plant([
            "Features/A/AViewModel.swift": "func observe() async {\n    for await home in repository.values({ $0.home }) {\n"
                + "        state = home\n        repository.loadHistory()\n    }\n}\n",
            "Features/Fine/FineViewModel.swift": "func observe() async {\n    repository.load(year)\n\n"
                + "    for await holidays in repository.values({ $0.year(year) }) {\n        state = .loaded(holidays)\n    }\n}\n"
        ])
        defer { try? FileManager.default.removeItem(at: root) }

        let found = try Self.loadInFlowViolations(in: root)

        #expect(found == ["Features/A/AViewModel.swift:4: asks to load on every value of the flow"])
    }

    static func loadInFlowViolations(in root: URL) throws -> [String] {
        var found: [String] = []

        for path in try swiftPaths(in: root) where path.hasPrefix("Features/") && path.hasSuffix("ViewModel.swift") {
            let text = ArchitectureTests.withoutDebugCode(try String(contentsOf: root.appending(path: path), encoding: .utf8))
            let lines = text.components(separatedBy: "\n")

            for (index, line) in lines.enumerated() where line.range(of: #"\bfor\s+await\b"#, options: .regularExpression) != nil {
                var depth = braces(line)
                var next = index + 1
                while depth > 0, next < lines.count {
                    let code = lines[next].replacingOccurrences(of: #"//.*"#, with: "", options: .regularExpression)
                    if code.range(of: #"\.load(?:[A-Z]\w*)?\("#, options: .regularExpression) != nil {
                        found.append("\(path):\(next + 1): asks to load on every value of the flow")
                    }
                    depth += braces(lines[next])
                    next += 1
                }
            }
        }

        return found.sorted()
    }

    // MARK: - Tests wait, they never sleep

    /// A test waits for the condition (`eventually`, `waitUntil`, `holdsThroughout`) and holds a request with the
    /// network's gate (`hold()`/`release()`), never a fixed time: a sleep passes on a fast Mac and fails on the CI
    /// runner, and a count of `Task.yield()` is a sleep counted in turns. A clock that matters is injected.
    @Test func testsNeverSleep() throws {
        let found = try Self.sleepViolations(in: Self.app.appending(path: "Tests"))

        #expect(found.isEmpty, Comment(rawValue: "\n" + found.joined(separator: "\n")))
    }

    @Test func theSleepRuleCatchesASleep() throws {
        let root = try Self.plant([
            "Data/AStoreTests.swift": "try? await Task.sleep(for: .milliseconds(100))\n",
            "Features/BTests.swift": "Thread.sleep(forTimeInterval: 0.1)\n",
            "Features/CTests.swift": "for _ in 0..<5 { await Task.yield() }\n",
            "Features/FineTests.swift": "// no Task.sleep here\nnetwork.hold()\n#expect(await eventually { done })\n"
        ])
        defer { try? FileManager.default.removeItem(at: root) }

        let found = try Self.sleepViolations(in: root)

        #expect(found.map { $0.components(separatedBy: ":")[0] } == ["Data/AStoreTests.swift", "Features/BTests.swift", "Features/CTests.swift"])
    }

    static func sleepViolations(in root: URL) throws -> [String] {
        // `Architecture/` plants sleeps in strings, on purpose.
        try swiftPaths(in: root)
            .filter { !$0.hasPrefix("Architecture/") }
            .flatMap { path in
                try String(contentsOf: root.appending(path: path), encoding: .utf8)
                    .components(separatedBy: "\n")
                    .enumerated()
                    .compactMap { index, line in
                        let code = line.replacingOccurrences(of: #"//.*"#, with: "", options: .regularExpression)
                        guard code.range(of: #"\b(Task|Thread)\.sleep\b|(?<![\w.])u?sleep\(|\bTask\.yield\(\)"#, options: .regularExpression) != nil else { return nil }
                        return "\(path):\(index + 1): \(line.trimmingCharacters(in: .whitespaces))"
                    }
            }
            .sorted()
    }

    // MARK: - Support

    static func swiftPaths(in root: URL) throws -> [String] {
        try FileManager.default.subpathsOfDirectory(atPath: root.path()).filter { $0.hasSuffix(".swift") }.sorted()
    }

    static func braces(_ line: String) -> Int {
        line.reduce(0) { $0 + ($1 == "{" ? 1 : $1 == "}" ? -1 : 0) }
    }

    static func plant(_ files: [String: String]) throws -> URL {
        let root = FileManager.default.temporaryDirectory.appending(path: "ScreenFlightAndWaitTests-\(UUID().uuidString)")
        for (path, text) in files {
            let file = root.appending(path: path)
            try FileManager.default.createDirectory(at: file.deletingLastPathComponent(), withIntermediateDirectories: true)
            try text.write(to: file, atomically: true, encoding: .utf8)
        }
        return root
    }
}
