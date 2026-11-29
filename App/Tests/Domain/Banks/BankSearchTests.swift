import Foundation
@testable import ReferenceApp
import Testing

struct BankSearchTests {
    private let brasil = Bank(id: "00000000", code: 1, name: "BCO DO BRASIL S.A.", fullName: "Banco do Brasil S.A.")
    private let itau = Bank(id: "60701190", code: 341, name: "ITAÚ UNIBANCO S.A.", fullName: "Itaú Unibanco S.A.")
    private let central = Bank(id: "00038166", code: nil, name: "BCO CENTRAL DO BRASIL", fullName: "Banco Central do Brasil")

    @Test func byNameIgnoringCaseAndAccents() {
        #expect(BankSearch.filter([brasil, itau, central], query: "itau") == [itau])
        #expect(BankSearch.filter([brasil, itau, central], query: "banco do brasil") == [brasil])
    }

    @Test func byCodeWithOrWithoutTheZeros() {
        #expect(BankSearch.filter([brasil, itau], query: "1") == [brasil])
        #expect(BankSearch.filter([brasil, itau], query: "001") == [brasil])
        #expect(BankSearch.filter([brasil, itau], query: "34") == [itau])
        #expect(BankSearch.filter([central], query: "1").isEmpty, "no code, no match by code")
    }

    @Test func anEmptyQueryShowsEveryBankByCodeWithTheOnesWithoutLast() {
        #expect(BankSearch.filter([central, itau, brasil], query: "  ") == [brasil, itau, central])
        #expect(brasil.formattedCode == "001")
        #expect(central.formattedCode == nil)
    }
}
