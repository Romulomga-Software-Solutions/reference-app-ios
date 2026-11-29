import CoreKitArchitecture
import Foundation
import Testing

/// The architecture written in `ARQUITETURA.md`, checked on the sources: a drift breaks this test with the file and
/// the line, instead of waiting for a review. A new rule of the architecture enters here with its text, proved by
/// planting a violation.
///
/// The rules read the production code only. Previews and the preview container live behind `#if DEBUG` (they build
/// view models and hand the container around on purpose), so each file is checked with its `#if DEBUG` branches
/// blanked out, line numbers kept.
struct ArchitectureTests {
    /// `App/Sources`, from this file's place in `App/Tests/Architecture/`.
    private let sources = Roots.sources

    @Test func theSourcesFollowTheArchitecture() throws {
        let models = ArchitectureCheck.modelTypeNames(in: sources.appending(path: "Data"))
        try #require(!models.isEmpty, "no @Model found: the path to Sources is wrong")

        let production = try Self.productionCopy(of: sources)
        defer { try? FileManager.default.removeItem(at: production) }

        let found = ArchitectureCheck.violations(in: production, rules: Self.rules(models: models), forbiddenFolders: ["Views", "ViewModels", "Core", "Utils", "Helpers", "Extensions"])

        #expect(found.isEmpty, Comment(rawValue: "\n" + found.joined(separator: "\n")))
    }

    /// The predicates are not vacuous: a wrong path or a renamed folder would make every rule pass.
    @Test func theRulesSeeTheScreens() throws {
        let files = try FileManager.default.subpathsOfDirectory(atPath: sources.path())

        #expect(!files.filter(Self.isView).isEmpty)
        #expect(!files.filter(Self.isViewModel).isEmpty)
        #expect(files.contains("App/DependencyContainer/DependencyContainer+Launch.swift"))
    }

    /// Every rule catches what it is for: one planted file per rule, and each rule's name must come back.
    @Test func everyRuleCatchesAPlantedViolation() throws {
        let planted: [String: (code: String, rule: String)] = [
            "Features/A/AView.swift": ("@State private var selected: ItemRecord?", "database object outside Data/"),
            "Features/A/AViewModel.swift": ("private var record: ItemRecord?", "database object outside Data/"),
            "Domain/D/DRule.swift": ("func apply(to record: ItemRecord) {}", "database object outside Data/"),
            "Features/B/BView.swift": ("let changes = store.revision", "write counter read by a screen"),
            "Data/Planted.swift": ("@Query var items: [ItemRecord]", "@Query"),
            "Features/B/BViewModel.swift": ("import SwiftData", "database reached by a screen"),
            "Features/C/CViewModel.swift": ("let now = Date()", "screen reads the clock, the defaults or the notification center"),
            "Features/C/CView.swift": ("CViewModel(store: store)", "view model built outside Navigation/"),
            "App/PlantedRoot.swift": ("PlantedViewModel(check: check)", "view model built outside Navigation/"),
            "Features/D/DView.swift": ("let store = AppStore(context: context)", "view builds a store or a service"),
            "DesignSystem/Components/Planted.swift": ("@Environment(AppCoordinator.self) private var coordinator", "component reads the coordinator or a dependency from the environment"),
            "Features/D/DViewModel.swift": ("let dependencies: DependencyContainer", "the container reached outside App/ and Navigation/"),
            "Navigation/MainTabView.swift": (".badge(dependencies.store.items().count)", "tab shell reads data (a badge is TabBadgesViewModel's)"),
            "Services/Settings/AppSettings.swift": ("let arguments = ProcessInfo.processInfo.arguments", "launch arguments read outside the composition root"),
            "App/PlantedView.swift": ("struct PlantedView: View {", "screen outside Features/"),
            "Features/E/EView.swift": (".onFirstAppear { }", "screen loads on onFirstAppear instead of .task"),
            "Features/F/FView.swift": ("viewModel.load()", "view calls viewModel.load( outside a one-line .task"),
            "Data/Observer.swift": ("NotificationCenter.default.addObserver(forName: name, object: nil, queue: .main) { _ in }", "notification posted or observed outside Services/"),
            "Data/Combine.swift": ("import Combine", "Combine or ObservableObject"),
            "Data/Toast.swift": ("import DSKit", "data layer imports a UI framework"),
            "Domain/A/ARule.swift": ("import SwiftUI", "domain rule reaches beyond Foundation"),
            "Domain/B/BRule.swift": ("let now = Date.now", "domain rule reaches beyond Foundation"),
            "Domain/C/CRule.swift": ("func save(in store: ReferenceAppStore) {}", "domain rule reaches beyond Foundation"),
            "Features/G/GView.swift": ("Label(\"Novo\", systemImage: \"plus\")", "SF Symbol named outside DesignSystem/Symbol.swift"),
            "Features/G2/G2View.swift": ("Image(isOn ? Symbol.pause : Symbol.play)", "SF Symbol handed over as an asset name"),
            "Features/G3/G3View.swift": ("Label(\"Tocar\", image: Symbol.play)", "SF Symbol handed over as an asset name"),
            "Data/Catch.swift": ("do { try run() } catch { }", "empty catch"),
            "Features/H/HViewModel.swift": ("import CoreKitNetwork", "network imported outside Data/ and App/"),
            "Navigation/Planted.swift": ("import CoreKitNetwork", "network imported outside Data/ and App/"),
            "Features/I/IViewModel.swift": ("private let engine: SyncEngine<BanksSync, ServerFailure>", "screen reaches the sync engine, a cache block or the network"),
            "Features/J/JView.swift": ("let cache = KeyedResource<Int, String, ServerFailure>(mapError: { _ in nil }) { _ in \"\" }", "screen reaches the sync engine, a cache block or the network"),
            "Features/K/KViewModel.swift": ("init(network: any NetworkServing) {}", "screen reaches the sync engine, a cache block or the network"),
            "Features/L/LView.swift": ("@State private var toast: DSToastMessage?", "screen copies the notice into its own state"),
            "DesignSystem/Components/Notice.swift": ("var notice: LocalizedStringResource?", "screen copies the notice into its own state"),
            "Features/M/MView.swift": ("let player = AudioPlayer()", "view builds a store or a service"),
            "Features/N/NView.swift": ("Text(count == 1 ? \"1 item\" : \"\\(count) itens\")", "plural with the number written by hand (the catalog's plural)"),
            "Features/O/OViewModel.swift": ("title = String(localized: \"Itens: \") + name", "product text glued together (one catalog sentence with arguments)"),
            "Features/P/PView.swift": ("Text(isEmpty ? \"Nenhum item\" : \"Itens\")", "view picks between two texts inside Text (LocalizedStringKey in the first branch)"),
            "DesignSystem/Components/Picker.swift": ("import Photos", "DesignSystem/ calls a service of the system (Services/)"),
            "DesignSystem/Location.swift": ("let manager = CLLocationManager()", "DesignSystem/ calls a service of the system (Services/)"),
            "App/Crash.swift": ("Crashlytics.crashlytics().setUserID(user.id)", "user identity sent to the crash reporter or the telemetry"),
            "Data/Items/ItemsFixtures.swift": ("let photo = URL(string: \"https://picsum.photos/200\")", "sample data points at the network in Release"),
            "Features/Q/QView.swift": (".sheet(isPresented: $showsPicker) {", "screen opened outside the navigation"),
            "App/PlantedCover.swift": (".fullScreenCover(item: $paywall) { source in", "screen opened outside the navigation")
        ]

        let found = try Self.check(Self.rules(models: ["ItemRecord"]), on: planted.mapValues { $0.code })

        for (path, violation) in planted.sorted(by: { $0.key < $1.key }) {
            #expect(found.contains { $0.hasPrefix(path + ":") && $0.contains(": \(violation.rule): ") }, "\(path) should break \"\(violation.rule)\"")
        }
    }

    /// The forms the rules must leave alone: a one-line `.task` load, a keypath environment value in a component.
    @Test func theRulesLeaveTheAllowedFormsAlone() throws {
        let found = try Self.check(Self.rules(models: ["ItemRecord"]), on: [
            "Features/A/AView.swift": ".task { await viewModel.load() }\n.task { await viewModel.observe() }\n",
            "DesignSystem/Components/Planted.swift": "@Environment(\\.dismiss) private var dismiss\n",
            "Services/Clock/Clock.swift": "NotificationCenter.default.addObserver(forName: name, object: nil, queue: .main) { _ in }\n",
            "App/DependencyContainer/DependencyContainer+Launch.swift": "ProcessInfo.processInfo.arguments\n",
            "App/RootView.swift": "struct RootView: View {\n",
            "Features/A/AViewModel.swift": "private(set) var items: [Item]\n",
            "Data/Items/Store+Items.swift": "extension ItemRecord { var item: Item }\n",
            "Domain/Items/ItemTitle.swift": "import Foundation\nstatic func isValid(_ text: String, at date: Date) -> Bool { true }\n",
            "Navigation/Destination.swift": "PlantedView(viewModel: PlantedViewModel(store: store))\n",
            "Navigation/MainTabView.swift": ".badge(badges.items)\nDestination.resolve(destination, dependencies: dependencies)\n",
            "Features/B/BViewModel.swift": "import CoreKitSync\nprivate(set) var status: SyncStatus<ServerFailure>\nvar holidays: Loadable<[Holiday], ServerFailure>\n",
            "Data/Holidays/HolidaysRepository.swift": "import CoreKitNetwork\nprivate let resource: KeyedResource<Int, [Holiday], ServerFailure>\n",
            "App/DependencyContainer/DependencyContainer+Live.swift": "import CoreKitNetwork\nlet engine: SyncEngine<BanksSync, ServerFailure>\n",
            "Features/L/LView.swift": ".dsToast(Bindable(viewModel).notice)\nlet player = AVPlayer(url: url)\nText(\"Segure por pelo menos 1 segundo.\")\n"
                + "Text(isEmpty ? LocalizedStringKey(\"Nenhum item\") : \"Itens\")\n",
            "Features/L/LViewModel.swift": "var notice: DSToastMessage?\nlet title: LocalizedStringResource = \"Itens: \\(name)\"\n"
                + "case .tooShort: \"Segure por pelo menos 1 segundo.\"\n",
            "DesignSystem/Components/Picker.swift": "import PhotosUI\n",
            "Services/Location/LocationProvider.swift": "import CoreLocation\n",
            "Features/S/SView.swift": "Image(systemName: isOn ? Symbol.pause : Symbol.play)\nImage(.logo)\ncase .image: Symbol.image\n"
                + "coordinator.navigate(to: .itemPicker(excluding: id)) { (item: Item) in viewModel.copy(from: item) }\n",
            "DesignSystem/Components/ShareSheet.swift": ".sheet(item: $file) { file in ActivitySheet(items: [file.url]) }\n"
        ])

        #expect(found.isEmpty, Comment(rawValue: "\n" + found.joined(separator: "\n")))
    }

    /// The container rule catches a screen or a store that takes the container, and leaves the root and the Destination
    /// alone.
    @Test func theContainerRuleCatchesWhatTakesTheContainer() throws {
        let found = try Self.check([Self.containerRule], on: [
            "Features/Planted/PlantedViewModel.swift": "init(dependencies: DependencyContainer) {}\n",
            "Data/PlantedStore.swift": "let container: DependencyContainer\n",
            "App/RootView.swift": "let dependencies: DependencyContainer\n",
            "Navigation/Destination.swift": "static func build(dependencies: DependencyContainer) {}\n"
        ])

        #expect(found.count == 2, Comment(rawValue: "\n" + found.joined(separator: "\n")))
        #expect(found.allSatisfy { $0.contains("Planted") })
    }

    /// A preview may build what production code may not: the `#if DEBUG` branch is blanked, the `#else` stays.
    @Test func debugCodeIsLeftOut() {
        let text = "a\n#if DEBUG\nDependencyContainer.preview()\n#else\nlive\n#endif\nb"

        #expect(Self.withoutDebugCode(text) == "a\n\n\n\nlive\n\nb")
    }

    // MARK: - Texts in the catalog

    /// A text reaches the String Catalog whole: Xcode extracts only the first branch of a literal ternary assigned to a
    /// property (`notice = offline ? "…" : "…"`, an optional) and drops a literal inside a tuple. The text goes through a
    /// typed constant (`let message: LocalizedStringResource = …`) or a `switch` of its own. The ternary spans lines,
    /// so this rule reads whole files instead of going through `ArchitectureCheck`.
    @Test func everyTextReachesTheCatalog() throws {
        let production = try Self.productionCopy(of: sources)
        defer { try? FileManager.default.removeItem(at: production) }

        #expect(try Self.unextractedTextViolations(in: production).isEmpty)
    }

    @Test func theCatalogRuleCatchesATernaryAndATuple() throws {
        let root = FileManager.default.temporaryDirectory.appending(path: "ArchitectureTests-catalog-\(UUID().uuidString)")
        defer { try? FileManager.default.removeItem(at: root) }
        let planted: [String: String] = [
            "Features/Ternary/TernaryViewModel.swift": "message = offline\n    ? \"Sem conexão.\"\n    : \"Falhou.\"\n",
            "Features/Tuple/TupleViewModel.swift": "case .denied: (\"Negado\", .bad)\n",
            "Features/Computed/ComputedViewModel.swift": "var screenTitle: String {\n    isNew ? \"Novo item\" : \"Editar item\"\n}\n",
            "Features/Func/FuncViewModel.swift": "func label() -> String {\n    return done ? \"Feito\" : \"Pendente\"\n}\n",
            "Features/Fine/FineViewModel.swift": "let text: LocalizedStringResource = offline ? \"Sem conexão.\" : \"Falhou.\"\nmessage = text\n"
                + "var title: LocalizedStringResource { isNew ? \"Novo\" : \"Editar\" }\n"
        ]
        for (path, text) in planted {
            let file = root.appending(path: path)
            try FileManager.default.createDirectory(at: file.deletingLastPathComponent(), withIntermediateDirectories: true)
            try text.write(to: file, atomically: true, encoding: .utf8)
        }

        let found = try Self.unextractedTextViolations(in: root)

        #expect(found == [
            "Features/Computed/ComputedViewModel.swift", "Features/Func/FuncViewModel.swift",
            "Features/Ternary/TernaryViewModel.swift", "Features/Tuple/TupleViewModel.swift"
        ])
    }

    static func unextractedTextViolations(in root: URL) throws -> [String] {
        let ternaryIntoProperty = #"(?m)^[ \t]*(?:self\.)?[A-Za-z_][\w.]* = [^\n?]+?\s*\n?\s*\?\s*"[^"\n]*"\s*\n?\s*:\s*"[^"\n]*""#
        // The same ternary as what a `String` property or function gives back (`var title: String { a ? "…" : "…" }`):
        // typed `String`, Xcode extracts only the first branch. A `LocalizedStringResource` one extracts both.
        let ternaryAsString = #"(?:\bvar\s+\w+\s*:\s*String\s*\{|->\s*String\s*\{)\s*(?:return\s+)?[^\n{}?]+\?\s*"[^"\n]*"\s*\n?\s*:\s*"[^"\n]*""#
        let literalTuple = #"\(\s*"[^"\n]*"\s*,\s*\.[a-z]"#

        return try FileManager.default.subpathsOfDirectory(atPath: root.path()).sorted().filter { path in
            guard path.hasSuffix(".swift") else { return false }
            let text = try String(contentsOf: root.appending(path: path), encoding: .utf8)
            return text.range(of: ternaryIntoProperty, options: .regularExpression) != nil
                || text.range(of: ternaryAsString, options: .regularExpression) != nil
                || text.range(of: literalTuple, options: .regularExpression) != nil
        }
    }

    // MARK: - Rules

    static func rules(models: [String]) -> [ArchitectureRule] {
        let anyModel = #"\b("# + models.joined(separator: "|") + #")\b"#

        return [
            // The `@Model` classes are how things are kept: `Data/` converts them to business models (`Domain/`), and
            // nothing else names them.
            ArchitectureRule("database object outside Data/", files: { !$0.hasPrefix("Data/") }, forbidding: anyModel),
            // Data that changes reaches a screen through `store.values`, never by reading the write counter.
            ArchitectureRule("write counter read by a screen", files: isScreen, forbidding: #"\.revision\b"#),
            // SwiftData's live query skips the view model and the values; the screens never reach the database.
            ArchitectureRule("@Query", files: { _ in true }, forbidding: #"@Query\b"#),
            ArchitectureRule("database reached by a screen", files: { isView($0) || isViewModel($0) }, forbidding: #"\\\.modelContext|^import SwiftData\b"#),
            // The time comes in as a parameter (`now: () -> Date`, passed by `Destination.resolve`) and the settings from
            // the container; a screen never reaches for the process-wide ones.
            ArchitectureRule(
                "screen reads the clock, the defaults or the notification center",
                files: { isView($0) || isViewModel($0) },
                forbidding: #"UserDefaults\.standard|NotificationCenter\.default|\bDate\(\)|\bDate\.now\b"#
            ),
            // Every view model is built in `Navigation/` (`Destination.resolve`, and `Destination.storeRecovery()` for the
            // screen the root shows without a route); a preview may build one inside `#if DEBUG`.
            ArchitectureRule(
                "view model built outside Navigation/",
                files: { !$0.hasPrefix("Navigation/") },
                forbidding: #"\b[A-Z]\w*ViewModel\("#
            ),
            // Players and recorders of the app's too; the system's `AVPlayer` may be a view's own state.
            ArchitectureRule(
                "view builds a store or a service",
                files: isView,
                forbidding: #"\b(?!AV)[A-Z]\w*(Store|Service|Client|Repository|Mock|Player|Recorder)\("#
            ),
            // The view model decides the whole toast (text, style, symbol) and its tests check it; the view only binds it
            // (`.dsToast(Bindable(viewModel).notice)`). A component neither: it gets the notice through a `@Binding` or
            // tells the screen through a closure.
            ArchitectureRule(
                "screen copies the notice into its own state",
                files: { isView($0) || $0.hasPrefix("DesignSystem/") },
                forbidding: #"@State\s+private\s+var\s+\w+\s*:\s*DSToastMessage\?|\bvar\s+(toast|notice)\s*:\s*LocalizedStringResource\?"#
            ),
            // A component gets data and closures; navigation and dependencies stay with the screen that uses it.
            ArchitectureRule(
                "component reads the coordinator or a dependency from the environment",
                files: isComponent,
                forbidding: #"@Environment\((Coordinator|AppCoordinator|TabNavigation|Navigator)\b|@Environment\([A-Z]\w*(Container|Store|Service|Settings|Clock|ViewModel)\b"#
            ),
            containerRule,
            // The tab shell is navigation: a number on a tab is a rule, so it comes from `TabBadgesViewModel` (built by
            // `Destination.tabBadges`), and the shell only draws it. The shell never reads the store or a stream.
            ArchitectureRule(
                "tab shell reads data (a badge is TabBadgesViewModel's)",
                files: { $0 == "Navigation/MainTabView.swift" },
                forbidding: #"\bdependencies\.\w+\.|\bstore\.|\.values\("#
            ),
            // SF Symbols are named once, by meaning, in `DesignSystem/Symbol.swift` (checked to exist by `SymbolTests`).
            ArchitectureRule(
                "SF Symbol named outside DesignSystem/Symbol.swift",
                files: { $0 != "DesignSystem/Symbol.swift" },
                forbidding: #"(systemImage|systemName):\s*""#
            ),
            // A `Symbol` is an SF Symbol's name: handed to `Image(_:)` or `image:` it asks the asset catalog for it and
            // draws nothing (the Homer's voice message play button, 21/11).
            ArchitectureRule(
                "SF Symbol handed over as an asset name",
                files: { _ in true },
                forbidding: #"\bImage\((?!systemName:)[^)\n]*\bSymbol\.|[(,]\s*image:\s*Symbol\."#
            ),
            // The domain only computes: value in, value out. It imports Foundation alone and reaches no database, screen,
            // container, analytics, clock or defaults; the time comes in as a parameter.
            ArchitectureRule(
                "domain rule reaches beyond Foundation",
                files: { $0.hasPrefix("Domain/") },
                forbidding: #"^import (?!(Foundation|CryptoKit)\b)\w+|\b(ReferenceAppStore|DependencyContainer|ModelContext|AnalyticsClient|UserDefaults|NotificationCenter)\b|\bDate\(\)|\bDate\.now\b"#
            ),
            // The data layer knows no screen: what to say and how to show it is the view model's and the view's.
            ArchitectureRule("data layer imports a UI framework", files: { $0.hasPrefix("Data/") }, forbidding: #"^import (SwiftUI|DSKit|UIKit)\b"#),
            // `App/` is the composition root and the app's lifecycle; whatever the user sees is a screen in
            // `Features/`, even one the root shows without a route (the store's recovery screen).
            ArchitectureRule(
                "screen outside Features/",
                files: { $0.hasPrefix("App/") && $0 != "App/RootView.swift" },
                forbidding: #"\bstruct\s+\w+\s*:\s*([\w.]+\s*,\s*)*View\b"#
            ),
            // `LaunchOptions` is read once, in the composition root.
            ArchitectureRule(
                "launch arguments read outside the composition root",
                files: { $0 != "App/DependencyContainer/DependencyContainer+Launch.swift" },
                forbidding: #"ProcessInfo\.processInfo\.(arguments|environment)"#
            ),
            // A screen reads its data in `.task` (`observe()`, or a form's idempotent `load()`); `onFirstAppear` is not
            // a loading place.
            ArchitectureRule("screen loads on onFirstAppear instead of .task", files: isView, forbidding: #"\.onFirstAppear\b"#),
            // Line by line, so the load goes on the `.task`'s own line: `.task { await viewModel.load() }`.
            ArchitectureRule("view calls viewModel.load( outside a one-line .task", files: isView, forbidding: #"^(?!.*\.task\s*\{).*\bviewModel\.load\("#),
            // Screens learn about a change from the store's stream, never from a notification: posting and observing
            // are for the services that bridge the system (`Services/`).
            ArchitectureRule(
                "notification posted or observed outside Services/",
                files: { !$0.hasPrefix("Services/") },
                forbidding: #"NotificationCenter\.default\.(post|addObserver)|\.addObserver\(forName:|\.post\(name:"#
            ),
            // The server is `Data/`'s: the repositories talk to it, the composition root builds it. A screen gets values
            // (`Loadable`, `SyncStatus`) and asks its repository; it never holds the engine, a cache block or the
            // network, and nothing else imports the network.
            ArchitectureRule(
                "network imported outside Data/ and App/",
                files: { !$0.hasPrefix("Data/") && !$0.hasPrefix("App/") },
                forbidding: #"^import CoreKitNetwork\b"#
            ),
            ArchitectureRule(
                "screen reaches the sync engine, a cache block or the network",
                files: { isView($0) || isViewModel($0) },
                forbidding: #"\b(SyncEngine|KeyedResource|PagedResource|SessionCaches|Outbox|BackgroundSync|NetworkServing|NetworkService)\b"#
            ),
            // Texts ("Textos e localização"): a plural with the number is the catalog's, never a branch on 1 whose text
            // says "1 …" (a fixed "1 segundo" is no branch); a product text is one catalog sentence with its parts as
            // arguments, never a fragment ending in a space or a colon, or a `+` next to a localized text; and a
            // ternary of two texts inside `Text` becomes a `String` the catalog never sees, so the first branch goes as
            // `LocalizedStringKey("…")`. Line by line: a ternary over several lines escapes the last one.
            ArchitectureRule(
                "plural with the number written by hand (the catalog's plural)",
                files: { _ in true },
                forbidding: #"(^\s*[?:]|==\s*1\s*\?|\bcase\s+1\s*:|\btrue\)\s*:)[^"\n]*(Text\()?"(?:[^"\n]*[^\d.,"\n])?1\s+\p{L}"#
            ),
            ArchitectureRule(
                "product text glued together (one catalog sentence with arguments)",
                files: { _ in true },
                forbidding: #"String\(localized:\s*"[^"\n]*[\s:]"\)|String\(localized:[^\n]*\)\s*\+|\+\s*String\(localized:"#
            ),
            ArchitectureRule(
                "view picks between two texts inside Text (LocalizedStringKey in the first branch)",
                files: isView,
                forbidding: #"\bText\([^()"]*\?\s*"[^"]*\p{L}[^"]*"\s*:"#
            ),
            // `DesignSystem/` draws: the camera roll, the contacts, the location, the microphone and the notifications
            // are `Services/`, reached by the screen's view model (`PhotosUI`'s picker is a view, and stays).
            ArchitectureRule(
                "DesignSystem/ calls a service of the system (Services/)",
                files: { $0.hasPrefix("DesignSystem/") },
                forbidding: #"^import (Photos|Contacts|CoreLocation|AVFoundation|UserNotifications|EventKit|CallKit|LocalAuthentication)\b"#
                    + #"|\b(PHPhotoLibrary|CNContactStore|CLLocationManager|AVAudioSession|UNUserNotificationCenter|AVCaptureDevice)\b"#
            ),
            // The crash reporter and the telemetry never say who the user is: no user id on Crashlytics or Sentry, no
            // `enduser.*` attribute on a span ("Analytics").
            ArchitectureRule(
                "user identity sent to the crash reporter or the telemetry",
                files: { _ in true },
                forbidding: #"\.setUserID\(|\bSentrySDK\.setUser\(|\bSentry\.User\(|"enduser\."#
            ),
            // Sample data a skeleton draws in Release (a `…Fixtures`/`…Mock` of `Sources/`) never points at the
            // network: a placeholder photo is a local asset or `nil`.
            ArchitectureRule(
                "sample data points at the network in Release",
                files: { $0.hasSuffix("Mock.swift") || $0.hasSuffix("Fixtures.swift") },
                forbidding: #"URL\(string:\s*"https?://"#
            ),
            ArchitectureRule("Combine or ObservableObject", files: { _ in true }, forbidding: #"^import Combine\b|\bObservableObject\b|@Published\b"#),
            ArchitectureRule("empty catch", files: { _ in true }, forbidding: #"catch\s*\{\s*\}"#),
            // Every screen of ours opens by its route, so the navigation reports it and a picker hands its value back
            // with `finish(with:)` (DECISOES 49). A system sheet (share) is a DesignSystem modifier.
            ArchitectureRule(
                "screen opened outside the navigation",
                files: { $0.hasPrefix("Features/") || $0.hasPrefix("App/") },
                forbidding: #"\.(sheet|fullScreenCover)\("#
            )
        ]
    }

    /// The container is the composition root's: the app's root and the builders in `Navigation/` hold it, and
    /// everything else (screens, stores, services) receives what it uses through its `init`, never the container.
    static let containerRule = ArchitectureRule(
        "the container reached outside App/ and Navigation/",
        files: { !$0.hasPrefix("App/") && !$0.hasPrefix("Navigation/") },
        forbidding: #"\bDependencyContainer\b"#
    )

    /// A screen's view (`<Screen>View.swift`, with its private subviews) or a component.
    @Sendable
    static func isView(_ path: String) -> Bool {
        (path.hasPrefix("Features/") && path.hasSuffix("View.swift")) || isComponent(path)
    }

    @Sendable
    static func isViewModel(_ path: String) -> Bool {
        path.hasPrefix("Features/") && path.hasSuffix("ViewModel.swift")
    }

    @Sendable
    static func isComponent(_ path: String) -> Bool {
        path.hasPrefix("DesignSystem/Components/")
    }

    @Sendable
    static func isScreen(_ path: String) -> Bool {
        path.hasPrefix("Features/") || path.hasPrefix("DesignSystem/")
    }

    // MARK: - Production code

    /// The rules run on files planted in a temporary folder.
    static func check(_ rules: [ArchitectureRule], on planted: [String: String]) throws -> [String] {
        let root = FileManager.default.temporaryDirectory.appending(path: "ArchitectureTests-planted-\(UUID().uuidString)")
        defer { try? FileManager.default.removeItem(at: root) }

        for (path, text) in planted {
            let file = root.appending(path: path)
            try FileManager.default.createDirectory(at: file.deletingLastPathComponent(), withIntermediateDirectories: true)
            try text.write(to: file, atomically: true, encoding: .utf8)
        }

        return ArchitectureCheck.violations(in: root, rules: rules, forbiddenFolders: [])
    }

    /// A copy of the Swift files under `root` with the `#if DEBUG` branches blanked out (the `#else` branch stays).
    static func productionCopy(of root: URL) throws -> URL {
        let copy = FileManager.default.temporaryDirectory.appending(path: "ArchitectureTests-\(UUID().uuidString)")
        let paths = try FileManager.default.subpathsOfDirectory(atPath: root.path()).filter { $0.hasSuffix(".swift") }

        for path in paths {
            let text = try String(contentsOf: root.appending(path: path), encoding: .utf8)
            let target = copy.appending(path: path)
            try FileManager.default.createDirectory(at: target.deletingLastPathComponent(), withIntermediateDirectories: true)
            try withoutDebugCode(text).write(to: target, atomically: true, encoding: .utf8)
        }

        return copy
    }

    static func withoutDebugCode(_ text: String) -> String {
        // One entry per open `#if`: whether its current branch is debug-only, and whether the `#if` was `DEBUG`.
        var stack: [(hidden: Bool, isDebug: Bool)] = []
        var lines: [String] = []

        for line in text.components(separatedBy: "\n") {
            let code = line.trimmingCharacters(in: .whitespaces)
            let parentHidden = stack.dropLast().last?.hidden ?? false

            if code.hasPrefix("#if") {
                let isDebug = code == "#if DEBUG"
                stack.append(((stack.last?.hidden ?? false) || isDebug, isDebug))
                lines.append("")
            } else if code.hasPrefix("#else") || code.hasPrefix("#elseif") {
                if let last = stack.last, last.isDebug { stack[stack.count - 1].hidden = parentHidden }
                lines.append("")
            } else if code.hasPrefix("#endif") {
                _ = stack.popLast()
                lines.append("")
            } else {
                lines.append(stack.last?.hidden == true ? "" : line)
            }
        }

        return lines.joined(separator: "\n")
    }
}
