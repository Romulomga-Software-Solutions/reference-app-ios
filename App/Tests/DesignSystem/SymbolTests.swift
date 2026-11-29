@testable import ReferenceApp
import Testing
import UIKit

/// `Symbol` (`DesignSystem/`): a wrong SF Symbol name shows nothing and breaks nothing, so each one is checked here.
@MainActor
struct SymbolTests {
    @Test(arguments: Symbol.all) func theSymbolExists(_ name: String) {
        #expect(UIImage(systemName: name) != nil, "\(name) is no SF Symbol")
    }
}
