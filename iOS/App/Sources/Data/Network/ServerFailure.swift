import CoreKitNetwork
import Foundation

/// What went wrong reading the server, as the screens tell it apart: no connection (the copy on screen stays, "Tentar de
/// novo" when the network is back) or anything else on the server's side. A screen never sees a `URLError` or a status
/// code.
enum ServerFailure: Error, Equatable, Sendable {
    case offline

    case server

    /// The repositories' `mapError`: `nil` is a cancellation (the request gave up, or `CoreKitNetwork` reports one in
    /// its own error type), which the cache blocks and the sync engine never count as a failure.
    static func map(_ error: any Error) -> ServerFailure? {
        switch error {
        case is CancellationError, NetworkClientError.requestCancelled:
            return nil

        case NetworkMonitorError.notConnected:
            return .offline

        case NetworkClientError.transport(let urlError):
            return map(urlError)

        case let urlError as URLError:
            switch urlError.code {
            case .cancelled: return nil
            case .notConnectedToInternet, .networkConnectionLost, .dataNotAllowed, .timedOut, .cannotConnectToHost, .cannotFindHost: return .offline
            default: return .server
            }

        default:
            return .server
        }
    }
}
