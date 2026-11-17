// swift-tools-version:6.0
import PackageDescription

// As regras puras do Teste App, sem UI nem SwiftData. Uma pasta por assunto. Roda no macOS também, para `swift test`
// rápido, e é a referência que o Android espelha no módulo `rules/`.
let package = Package(
    name: "TesteAppRules",
    platforms: [.iOS(.v17), .macOS(.v14)],
    products: [
        .library(name: "TesteAppRules", targets: ["TesteAppRules"]),
    ],
    targets: [
        .target(name: "TesteAppRules"),
        .testTarget(name: "TesteAppRulesTests", dependencies: ["TesteAppRules"]),
    ]
)
