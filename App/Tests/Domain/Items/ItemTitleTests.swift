import Testing
@testable import ReferenceApp

/// `ItemTitle` (`Domain/Items/`).
struct ItemTitleTests {
    @Test func blankIsNotATitle() {
        #expect(!ItemTitle.isValid("   "))
    }

    @Test func spacesAroundAreDropped() {
        #expect(ItemTitle.normalized("  Comprar pão ") == "Comprar pão")
        #expect(ItemTitle.isValid("  Comprar pão "))
    }

    @Test func tooLongIsNotATitle() {
        #expect(!ItemTitle.isValid(String(repeating: "a", count: ItemTitle.maxLength + 1)))
    }

    @Test func aTitleOfExactlyTheMaximumLengthIsValid() {
        #expect(ItemTitle.isValid(String(repeating: "a", count: ItemTitle.maxLength)))
    }
}
