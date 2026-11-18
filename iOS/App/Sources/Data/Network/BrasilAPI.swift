import CoreKitNetwork
import Foundation

/// The public API the demo screens read (no account, no key): holidays and banks.
enum BrasilAPI {
    static let baseURL = URL(string: "https://brasilapi.com.br/api/")!

    static func holidays(year: Int) -> String { "feriados/v1/\(year)" }

    static let banks = "banks/v1"
}

#if DEBUG
/// The server of previews, `--uitests` and the app hosting the tests: canned answers, so nothing leaves the device and
/// every run sees the same data. They go through the same decoding as the real ones.
struct SampleNetwork: NetworkServing {
    func request<Response: Decodable & Sendable>(
        path: String,
        method: HTTPMethod,
        headers: [String: String],
        queryParameters: [String: String]?,
        body: (any Encodable & Sendable)?,
        retryPolicy: RetryPolicy?,
        responseType: Response.Type
    ) async throws -> Response {
        try JSONDecoder().decode(Response.self, from: Data(Self.answer(for: path).utf8))
    }

    func request(
        path: String,
        method: HTTPMethod,
        headers: [String: String],
        queryParameters: [String: String]?,
        body: (any Encodable & Sendable)?,
        retryPolicy: RetryPolicy?
    ) async throws {}

    func requestWithResponse<Response: Decodable & Sendable>(
        path: String,
        method: HTTPMethod,
        headers: [String: String],
        queryParameters: [String: String]?,
        body: (any Encodable & Sendable)?,
        retryPolicy: RetryPolicy?,
        responseType: Response.Type
    ) async throws -> NetworkResponse<Response> {
        throw NetworkClientError.invalidResponse
    }

    static func answer(for path: String) throws -> String {
        if path == BrasilAPI.banks { return banks }

        if path.hasPrefix("feriados/v1/"), let year = Int(path.dropFirst("feriados/v1/".count)) { return holidays(year) }

        throw NetworkResponseError.notFound(path)
    }

    static func holidays(_ year: Int) -> String {
        """
        [{"date":"\(year)-01-01","name":"Confraternização mundial","type":"national"},
         {"date":"\(year)-04-21","name":"Tiradentes","type":"national"},
         {"date":"\(year)-09-07","name":"Independência do Brasil","type":"national"},
         {"date":"\(year)-12-25","name":"Natal","type":"national"}]
        """
    }

    static let banks = """
        [{"ispb":"00000000","name":"BCO DO BRASIL S.A.","code":1,"fullName":"Banco do Brasil S.A."},
         {"ispb":"00360305","name":"CAIXA ECONOMICA FEDERAL","code":104,"fullName":"Caixa Econômica Federal"},
         {"ispb":"60701190","name":"ITAÚ UNIBANCO S.A.","code":341,"fullName":"Itaú Unibanco S.A."},
         {"ispb":"18236120","name":"NU PAGAMENTOS - IP","code":260,"fullName":"Nu Pagamentos S.A. - Instituição de Pagamento"},
         {"ispb":"00038166","name":"BCO CENTRAL DO BRASIL","code":null,"fullName":"Banco Central do Brasil"}]
        """
}
#endif
