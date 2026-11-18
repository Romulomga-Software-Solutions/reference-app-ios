import Foundation

/// What went wrong reading the server, as the screens tell it apart: no connection (the copy on screen stays, "Tentar de
/// novo" when the network is back) or anything else on the server's side. A screen never sees a `URLError` or a status
/// code. It lives here because the screens and `DesignSystem/` see it; turning a network error into it is `Data/`'s
/// (`ServerFailure.map`, in `Data/Network/`).
enum ServerFailure: Error, Equatable, Sendable {
    case offline

    case server
}
