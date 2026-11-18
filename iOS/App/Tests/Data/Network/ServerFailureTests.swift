import CoreKitNetwork
import Foundation
import Testing
@testable import ReferenceApp

/// What a screen tells apart, and the cancellations that are never a failure (the cache blocks and the engine take
/// `nil` as "the request gave up").
struct ServerFailureTests {
    @Test func cancellationsAreNoFailure() {
        #expect(ServerFailure.map(CancellationError()) == nil)
        #expect(ServerFailure.map(NetworkClientError.requestCancelled) == nil)
        #expect(ServerFailure.map(URLError(.cancelled)) == nil)
        #expect(ServerFailure.map(NetworkClientError.transport(URLError(.cancelled))) == nil)
    }

    @Test func noConnectionIsOffline() {
        #expect(ServerFailure.map(NetworkMonitorError.notConnected) == .offline)
        #expect(ServerFailure.map(URLError(.notConnectedToInternet)) == .offline)
        #expect(ServerFailure.map(NetworkClientError.transport(URLError(.timedOut))) == .offline)
    }

    @Test func anythingElseIsTheServers() {
        #expect(ServerFailure.map(NetworkResponseError.internalServerError(nil)) == .server)
        #expect(ServerFailure.map(NetworkClientError.decodingFailed("x")) == .server)
        #expect(ServerFailure.map(URLError(.badServerResponse)) == .server)
    }
}
