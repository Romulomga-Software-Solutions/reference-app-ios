// swift-tools-version: 6.0

import PackageDescription

// The architecture rules of the app, read from the sources as text (CoreKitArchitecture) and as syntax (Harmonize).
// A macOS package on purpose: `swift test` here never builds the app, so the end-of-task hook runs in seconds.
let package = Package(
    name: "ArchitectureRules",
    platforms: [.macOS(.v14)],
    dependencies: [
        .package(url: "https://github.com/Romulomga/CoreKit", from: "0.1.27"),
        .package(url: "https://github.com/perrystreetsoftware/Harmonize.git", from: "1.3.0"),
    ],
    targets: [
        .testTarget(
            name: "ArchitectureRulesTests",
            dependencies: [
                .product(name: "CoreKitArchitecture", package: "CoreKit"),
                .product(name: "Harmonize", package: "Harmonize"),
                .product(name: "HarmonizeSemantics", package: "Harmonize"),
            ]
        ),
    ]
)
