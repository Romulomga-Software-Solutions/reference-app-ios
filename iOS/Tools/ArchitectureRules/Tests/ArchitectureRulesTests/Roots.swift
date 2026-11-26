import Foundation

/// Where the rules read from: `iOS/App`, from this file's place in `iOS/Tools/ArchitectureRules/Tests/ArchitectureRulesTests/`.
/// A macOS package on purpose: `swift test` here never builds the app, so the end-of-task hook runs in seconds.
enum Roots {
    static let app = URL(filePath: #filePath)
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .appending(path: "App")

    static let sources = app.appending(path: "Sources")
    static let tests = app.appending(path: "Tests")
}
