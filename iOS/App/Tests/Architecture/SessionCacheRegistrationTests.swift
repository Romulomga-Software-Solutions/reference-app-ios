import Foundation
import Testing

/// Every cache in memory is a `SessionCache` that the container builds inside `sessionCaches.keep(...)`, so the end of a
/// session empties it. A new repository of `Data/` with a `clear()` that is not one, or that the container builds
/// without `keep`, would keep the user who left: it fails here. Read from the sources, as `ArchitectureTests` reads them.
struct SessionCacheRegistrationTests {
    /// `iOS/App/Sources`, from this file's place in `iOS/App/Tests/Architecture/`.
    private let sources = URL(filePath: #filePath)
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .appending(path: "Sources")

    @Test func everyCacheIsKeptBySessionCaches() throws {
        let data = try Self.sources(in: sources.appending(path: "Data"))
        let container = try Self.sources(in: sources.appending(path: "App/DependencyContainer"))

        let audit = try Self.audit(data: data, container: container.values.joined(separator: "\n"))

        #expect(!audit.caches.isEmpty, "no cache found in Data/: did the path change?")
        #expect(audit.notACache.isEmpty, "make them a SessionCache: \(audit.notACache)")
        #expect(audit.notKept.isEmpty, "build them inside sessionCaches.keep(...): \(audit.notKept)")
    }

    /// The rule sees a `clear()` in the class or in an extension of it, takes a `SessionCache` itself or through a
    /// protocol, and catches a class with a `clear()` that is not one and a cache the container builds without `keep`.
    @Test func theRuleCatchesACacheLeftOut() throws {
        let data = [
            "Faq/FaqSnapshot.swift": "protocol FaqReading: SessionCache<FaqSnapshot> {\n    func load()\n}\n",
            "Faq/FaqRepository.swift": "final class FaqRepository: FaqReading {\n    func clear() { faq.clear() }\n}\n",
            "Events/EventsRepository.swift": "final class EventsRepository: SessionCache {\n    func clear() { events.clear() }\n}\n",
            "Planted/PlantedStore.swift": "@MainActor\nfinal class PlantedStore {\n    func clear() { items.clear() }\n}\n",
            "Loose/LooseStore.swift": "final class LooseStore: SessionCache {\n    func clear() {}\n}\n",
            "Split/SplitStore.swift": "final class SplitStore: SessionCache {\n}\n\nextension SplitStore {\n    func clear() {}\n}\n",
            "Types/TypesStore.swift": "final class TypesStore {\n    private let types: KeyedResource<Int, [String], ServerFailure>\n}\n"
        ]
        let container = """
        faq = sessionCaches.keep(FaqRepository(network: network))
        events = sessionCaches.keep(
            EventsRepository(network: network)
        )
        split = sessionCaches.keep(SplitStore())
        loose = LooseStore(network: network)
        """

        let audit = try Self.audit(data: data, container: container)

        #expect(audit.caches == ["EventsRepository", "FaqRepository", "LooseStore", "PlantedStore", "SplitStore", "TypesStore"])
        #expect(audit.notACache == ["PlantedStore", "TypesStore"])
        #expect(audit.notKept == ["LooseStore"])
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

    /// Every cache of the session in `data` (path in `Data/` → source): a class with a `clear()` or holding a
    /// `KeyedResource`/`PagedResource`. A cache is a
    /// `SessionCache` itself or through a protocol that refines it, and the container builds it only inside
    /// `sessionCaches.keep(`.
    private static func audit(
        data: [String: String], container: String
    ) throws -> (caches: Set<String>, notACache: [String], notKept: [String]) {
        let texts = Array(data.values)
        var refinements: Set<String> = ["SessionCache"]

        for text in texts {
            for match in text.matches(of: /protocol\s+(\w+)\s*:\s*SessionCache\b/) { refinements.insert(String(match.output.1)) }
        }

        var caches: Set<String> = []
        var notACache: [String] = []

        for text in texts {
            for match in text.matches(of: /final\s+class\s+(\w+)\b([^{]*)\{/) {
                let name = String(match.output.1)
                // The class and its extensions in the same file.
                let extensions = text.matches(of: try #require(try? Regex("extension\\s+\(name)\\b[^{]*\\{")))
                let bodies = [match.range] + extensions.map(\.range)

                // A cache clears itself, or holds one of CoreKit's blocks (a cache that forgot its `clear()` is still one).
                guard bodies.contains(where: { range in
                    let body = block(in: text, openingAt: text.index(before: range.upperBound))

                    return body.contains(/\bfunc\s+clear\(\)/) || body.contains(/\b(KeyedResource|PagedResource)</)
                }) else { continue }

                caches.insert(name)
                let conformances = match.output.2.matches(of: /\w+/).map { String($0.output) }
                if refinements.isDisjoint(with: conformances) { notACache.append(name) }
            }
        }

        // Each construction, with what stands right before it (spaces and line breaks aside).
        let notKept = caches.filter { name in
            container.ranges(of: "\(name)(").contains { range in
                let before = container[..<range.lowerBound]
                let isWord = before.last.map { $0.isLetter || $0.isNumber || $0 == "_" } ?? false

                return !isWord && !before.replacing(/\s+/, with: "").hasSuffix("sessionCaches.keep(")
            }
        }

        return (caches, notACache.sorted(), notKept.sorted())
    }

    /// The text of the block that opens at the brace at `open`, up to the brace that closes it.
    private static func block(in text: String, openingAt open: String.Index) -> Substring {
        var depth = 0
        var index = open

        while index < text.endIndex {
            switch text[index] {
            case "{": depth += 1
            case "}":
                depth -= 1
                if depth == 0 { return text[open...index] }
            default: break
            }

            index = text.index(after: index)
        }

        return text[open...]
    }
}
