import SwiftUI

/// Builds the screen of any destination for a shell's `NavigationHost` (the tab bar): the one door a shell has to the
/// dependencies, and only through `Destination.resolve`.
@MainActor
struct ScreenBuilder {
    private let dependencies: DependencyContainer

    init(dependencies: DependencyContainer) {
        self.dependencies = dependencies
    }

    func screen(for destination: Destination) -> some View {
        Destination.resolve(destination, dependencies: dependencies)
    }
}
