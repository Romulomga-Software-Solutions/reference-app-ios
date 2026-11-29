import Foundation
import Harmonize
import HarmonizeSemantics
import Testing

/// The structural rules (`.claude/rules/ios/`, "garantido: Harmonize"), read as syntax by Harmonize. Each failure says
/// the rule, why, and what to write instead. A `baseline:` lists the violations of 26/11/2026, frozen for the team to
/// decide; Harmonize fails when an entry starts passing, so the list only shrinks.
///
/// Serialized: Harmonize builds its file cache with `concurrentPerform`, and two rules building it at once deadlock.
@Suite(.serialized) struct StructureRules {

    static let app = "App/Sources"
    static let features = "App/Sources/Features"

    // MARK: - Screens and view models

    /// Screens that share a view model, each with its reason in `ARQUITETURA.md` (none in the skeleton).
    static let screensSharingAViewModel: [String] = []

    /// The rules see the code: an empty scope would pass every rule without reading anything.
    @Test func theRulesSeeTheSources() {
        let features = Harmonize.productionCode().on(Self.features)

        #expect(features.structs(includeNested: false).filter { $0.conforms(to: "View") && $0.isScreen }.count >= 5)
        #expect(features.classes(includeNested: false).withNameEndingWith("ViewModel").count >= 5)
        #expect(Harmonize.productionCode().on("\(Self.app)/Domain").sources().count >= 3)
    }

    @Test func everyScreenHasAViewModel() {
        let screens = Harmonize.productionCode()
            .on(Self.features)
            .structs(includeNested: false)
            .filter { $0.conforms(to: "View") && $0.isScreen }
            .withoutName(Self.screensSharingAViewModel)

        screens.assertTrue(rule: Rule(
            id: "every screen has a view model",
            description: "Every screen (`struct <Tela>View: View` in `<Tela>View.swift` under Features/) has `<Tela>ViewModel` in the same folder.",
            rationale: "The view only draws; state and rules live in the view model, built by the route in Navigation/.",
            fixHint: "Create `<Tela>ViewModel.swift` next to the view (`@MainActor @Observable final class`) "
                + "and build it in its route: `Navigation/Destination.swift` (or `Navigation/<Feature>Navigation.swift` "
                + "once the routes split by feature).",
            goodExample: "Features/Holidays/HolidaysView.swift + HolidaysViewModel.swift"
        )) { screen in
            screen.siblingExists(named: screen.name.dropLast("View".count) + "ViewModel.swift")
        }
    }

    @Test func viewModelsAreMainActorObservableFinalClasses() {
        let viewModels = Harmonize.productionCode().on(Self.app).classes(includeNested: false).withNameEndingWith("ViewModel")

        viewModels.assertTrue(rule: Rule(
            id: "view models are main-actor observable final classes",
            description: "A view model is `@MainActor @Observable final class <Tela>ViewModel`.",
            rationale: "SwiftUI observes it without Combine; the main actor is where the screen reads it.",
            fixHint: "Declare it as `@MainActor @Observable final class XViewModel`.",
            badExample: "class XViewModel: ObservableObject",
            goodExample: "@MainActor @Observable final class XViewModel"
        )) { model in
            let attributes = Set(model.attributes.map(\.name))
            return model.modifiers.contains(.final) && attributes.isSuperset(of: ["MainActor", "Observable"])
        }
    }

    @Test func viewModelsHoldNoNavigator() {
        let viewModels = Harmonize.productionCode().on(Self.app).classes(includeNested: false).withNameEndingWith("ViewModel")

        viewModels.assertFalse(rule: Rule(
            id: "view models hold no navigator",
            description: "A view model never holds a `Navigator` or a `Coordinator`.",
            rationale: "The view model returns the route; the view navigates through the coordinator of its stack.",
            fixHint: "Return a `Destination` from the action and let the view call the coordinator."
        )) { model in
            model.variables.contains { variable in
                let type = variable.typeAnnotation?.name ?? ""
                return type.contains("Coordinator") || type.contains("Navigator")
            }
        }
    }

    @Test func everyViewModelHasItsTests() {
        let viewModels = Harmonize.productionCode()
            .on(Self.features)
            .classes(includeNested: false)
            .withNameEndingWith("ViewModel")
            .filter { $0.fileBaseName == $0.name }

        viewModels.assertTrue(rule: Rule(
            id: "every view model has its tests",
            description: "Every `<X>ViewModel.swift` has `<X>ViewModelTests.swift` at the same path under App/Tests/.",
            rationale: "Every view model is tested in the file that mirrors the screen (`.claude/rules/ios/testes.md`).",
            fixHint: "Create `App/Tests/Features/<same folders>/<X>ViewModelTests.swift`."
        )) { model in
            model.mirroredTestExists()
        }
    }

    // MARK: - Features

    /// Types one feature uses from another on 26/11/2026, for the team to decide (owner: the rule has no suffix exception).
    /// One entry per type and per feature that uses it ("Type <- UsingFeature"): a new use of a listed type still fails.
    static let crossFeatureBaseline: [String] = []

    @Test func featuresDoNotReachIntoEachOther() {
        let sources = Harmonize.productionCode().on(Self.features).sources()
        // Who declares each type the feature shows outside its file (private and fileprivate stay home).
        var owners: [String: Set<String>] = [:]

        for source in sources {
            for name in source.visibleTopLevelTypeNames {
                owners[name, default: []].insert(source.feature ?? "")
            }
        }

        // Every name a feature declares, nested and private included: its own `Field` is not another feature's `Field`.
        var declared: [String: Set<String>] = [:]

        for source in sources {
            declared[source.feature ?? "", default: []].formUnion(source.allTypeNames)
        }

        var crossing: Set<String> = []

        for source in sources {
            let feature = source.feature ?? ""
            let own = declared[feature] ?? []
            let words = Set(source.source.split { !$0.isLetter && !$0.isNumber && $0 != "_" }.map(String.init))

            // A name the feature declares itself is its own, even if another feature has one too.
            for word in words {
                guard let declaredIn = owners[word], !declaredIn.contains(feature), !own.contains(word) else { continue }
                crossing.insert("\(word) <- \(feature)")
            }
        }

        crossing.sorted().assertSameAsBaseline(Self.crossFeatureBaseline, rule: Rule(
            id: "features do not reach into each other",
            description: "A type declared in Features/<A>/ is never used by Features/<B>/.",
            rationale: "A feature is a closed box: what two features share is a model, a component, a service or a route.",
            fixHint: "Move the shared type to Domain/, DesignSystem/, Services/ or Navigation/, or pass the value through the route."
        ))
    }

    // MARK: - Domain, Data, Navigation

    @Test func theDomainDeclaresOnlyValues() {
        let domain = Harmonize.productionCode().on("\(Self.app)/Domain")

        let references: [String] = domain.classes(includeNested: true).map { $0.name } + domain.actors(includeNested: true).map { $0.name }

        references.assertSameAsBaseline([], rule: Rule(
            id: "domain declares only values",
            description: "Domain/ declares only `struct` and `enum` (Equatable, Sendable).",
            rationale: "A business model is a value: the repository hands it over, the view model keeps it, the DTO becomes it.",
            fixHint: "Turn the class into a struct; state that changes belongs to a repository or a view model."
        ))
    }

    @Test func aRepositoryProtocolHasItsDouble() {
        let protocols = Harmonize.productionCode().on("\(Self.app)/Data").protocols(includeNested: false).withNameEndingWith("Repository")

        protocols.assertTrue(rule: Rule(
            id: "a repository protocol has its double",
            description: "A `protocol XRepository` exists only with `XRepositoryMock` in App/Tests/Mocks/.",
            rationale: "A protocol only where a test swaps the repository for a double (decision 17 of DECISOES.md).",
            fixHint: "Use the class itself; the protocol comes back with its double, in the same commit."
        )) { proto in
            let mocks = Roots.tests.appending(path: "Mocks/\(proto.name)Mock.swift")
            return FileManager.default.fileExists(atPath: mocks.path())
        }
    }

    @Test func destinationsLiveInNavigation() {
        let destinations = Harmonize.productionCode().on(Self.app).enums(includeNested: false).withNameEndingWith("Destination")

        destinations.assertTrue(rule: Rule(
            id: "destinations live in Navigation/<Feature>Navigation.swift",
            description: "`enum <Feature>Destination` lives in Navigation/<Feature>Navigation.swift (or Navigation/Destination.swift).",
            rationale: "The route builds the screen; one file per feature keeps routes and their `screen` together.",
            fixHint: "Move the enum and its `screen(dependencies:)` to Navigation/<Feature>Navigation.swift."
        )) { destination in
            let path = destination.relativePath
            return path.hasPrefix("Navigation/") && (path.hasSuffix("Navigation.swift") || path.hasSuffix("Destination.swift"))
        }
    }

    // MARK: - UIKit bridges

    /// The bridges to UIKit the app allows, each with its reason in `.claude/rules/ios/ui.md` (none in the skeleton).
    static let allowedUIKitBridges: [String] = []

    @Test func uiKitBridgesOnlyWhereListed() {
        let scope = Harmonize.productionCode().on(Self.app)
        let bridges = (scope.structs(includeNested: true) as [any NamedDeclaration & SourceCodeProviding & InheritanceProviding])
            + (scope.classes(includeNested: true) as [any NamedDeclaration & SourceCodeProviding & InheritanceProviding])

        bridges
            .filter { $0.conforms(to: "UIViewRepresentable") || $0.conforms(to: "UIViewControllerRepresentable") }
            .map(\.name)
            .sorted()
            .assertWithin(Self.allowedUIKitBridges, rule: Rule(
                id: "UIKit bridges only where listed",
                description: "A `UIViewRepresentable`/`UIViewControllerRepresentable` exists only in the list of .claude/rules/ios/ui.md.",
                rationale: "SwiftUI only; a bridge is an escape hatch for what SwiftUI cannot do (player layer, gestures, system views).",
                fixHint: "Use SwiftUI; if a bridge is really needed, ask the owner and add it to the list (rule and ui-visual.md)."
            ))
    }
}

// MARK: - Helpers

extension SourceCodeProviding {
    /// The path under App/Sources, as the rules name it.
    var relativePath: String {
        let path = sourceCodeLocation.sourceFilePath?.standardizedFileURL.path() ?? ""
        let root = Roots.sources.standardizedFileURL.path()
        return path.hasPrefix(root) ? String(path.dropFirst(root.count)).trimmingCharacters(in: CharacterSet(charactersIn: "/")) : path
    }

    var fileBaseName: String {
        sourceCodeLocation.sourceFilePath?.deletingPathExtension().lastPathComponent ?? ""
    }

    func siblingExists(named name: String) -> Bool {
        guard let url = sourceCodeLocation.sourceFilePath else { return false }
        return FileManager.default.fileExists(atPath: url.deletingLastPathComponent().appending(path: name).path())
    }

    /// `Tests/<same folders>/<File>Tests.swift`.
    func mirroredTestExists() -> Bool {
        let test = Roots.tests.appending(path: relativePath.replacingOccurrences(of: ".swift", with: "Tests.swift"))
        return FileManager.default.fileExists(atPath: test.path())
    }
}

extension Struct {
    /// A screen: the struct named after its file, `<Tela>View` in `<Tela>View.swift`.
    var isScreen: Bool {
        name.hasSuffix("View") && fileBaseName == name && !modifiers.contains(.private) && !modifiers.contains(.fileprivate)
    }

    func conforms(to name: String) -> Bool {
        inheritanceTypesNames.contains(name)
    }
}

extension InheritanceProviding {
    func conforms(to name: String) -> Bool {
        inheritanceTypesNames.contains(name)
    }
}

extension SwiftSourceCode {
    /// Every type the file declares, at any depth and visibility.
    var allTypeNames: Set<String> {
        var names: [String] = []
        names += classes(includeNested: true).map { $0.name }
        names += structs(includeNested: true).map { $0.name }
        names += enums(includeNested: true).map { $0.name }
        names += protocols(includeNested: true).map { $0.name }
        names += actors(includeNested: true).map { $0.name }
        return Set(names)
    }

    /// The top-level types of the file that another file can see (not `private`/`fileprivate`).
    var visibleTopLevelTypeNames: [String] {
        // `includeNested: false` still hands over a type nested in another one: keep only those without a parent.
        let hidden: (any ModifiersProviding & ParentDeclarationProviding) -> Bool = {
            $0.parent != nil || $0.modifiers.contains(.private) || $0.modifiers.contains(.fileprivate)
        }
        var names: [String] = []
        names += classes(includeNested: false).filter { !hidden($0) }.map { $0.name }
        names += structs(includeNested: false).filter { !hidden($0) }.map { $0.name }
        names += enums(includeNested: false).filter { !hidden($0) }.map { $0.name }
        names += protocols(includeNested: false).filter { !hidden($0) }.map { $0.name }
        names += actors(includeNested: false).filter { !hidden($0) }.map { $0.name }
        return names
    }

    /// The feature folder (`Features/<Feature>/…`), or nil outside Features/.
    var feature: String? {
        let parts = filePath?.standardizedFileURL.pathComponents ?? []
        guard let index = parts.firstIndex(of: "Features"), index + 1 < parts.count else { return nil }
        return parts[index + 1]
    }
}

extension Array where Element == SwiftSourceCode {
    func withoutName(_ names: [String]) -> [SwiftSourceCode] {
        filter { !names.contains($0.fileName ?? "") }
    }
}

extension Array where Element == String {
    /// Fails on every name not in `baseline`, and on every baseline entry that no longer happens (the list only shrinks).
    func assertSameAsBaseline(_ baseline: [String], rule: Rule, sourceLocation: SourceLocation = #_sourceLocation) {
        let found = Set(self)

        for name in found.subtracting(baseline).sorted() {
            Issue.record(Comment(rawValue: "\(name)\n\(rule.message)"), sourceLocation: sourceLocation)
        }

        for stale in Set(baseline).subtracting(found).sorted() {
            let message = "Stale baseline entry '\(stale)' of rule '\(rule.id)': it no longer happens, remove it."
            Issue.record(Comment(rawValue: message), sourceLocation: sourceLocation)
        }
    }

    /// Fails on every name not in `allowed` (an allow list, not a baseline: an unused entry is fine).
    func assertWithin(_ allowed: [String], rule: Rule, sourceLocation: SourceLocation = #_sourceLocation) {
        for name in Set(self).subtracting(allowed).sorted() {
            Issue.record(Comment(rawValue: "\(name)\n\(rule.message)"), sourceLocation: sourceLocation)
        }
    }
}
