import CoreKitNetwork
import Foundation

extension ServerFailure {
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
