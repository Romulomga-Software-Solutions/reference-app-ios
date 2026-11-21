import CoreKitNetwork
import Foundation
import os
@testable import ReferenceApp

/// The server, scripted per path: an answer (JSON text) or an error, the paths asked, and a gate to hold a request in
/// flight. Answers go through the app's real decoding.
final class NetworkServingMock: NetworkServing {
    private struct State {
        var answers: [String: Result<String, any Error>] = [:]
        var calls: [String] = []
        var isHeld = false
        var waiting: [CheckedContinuation<Void, Never>] = []
    }

    private let state = OSAllocatedUnfairLock(initialState: State())

    var calls: [String] { state.withLock { $0.calls } }

    var waitingCount: Int { state.withLock { $0.waiting.count } }

    func answer(_ path: String, with json: String) {
        state.withLock { $0.answers[path] = .success(json) }
    }

    func fail(_ path: String, with error: any Error) {
        state.withLock { $0.answers[path] = .failure(error) }
    }

    func hold() {
        state.withLock { $0.isHeld = true }
    }

    func release() {
        let waiting = state.withLock { state in
            state.isHeld = false
            defer { state.waiting = [] }
            return state.waiting
        }

        waiting.forEach { $0.resume() }
    }

    func request<Response: Decodable & Sendable>(
        path: String,
        method: HTTPMethod,
        headers: [String: String],
        queryParameters: [String: String]?,
        body: (any Encodable & Sendable)?,
        retryPolicy: RetryPolicy?,
        responseType: Response.Type
    ) async throws -> Response {
        state.withLock { $0.calls.append(path) }

        await withCheckedContinuation { continuation in
            let goesOn = state.withLock { state in
                guard state.isHeld else { return true }
                state.waiting.append(continuation)
                return false
            }

            if goesOn { continuation.resume() }
        }

        // Cancelled while held, it fails as the real network does, so a test of leaving sees what the app sees.
        if Task.isCancelled { throw NetworkClientError.requestCancelled }

        switch state.withLock({ $0.answers[path] }) {
        case .success(let json):
            return try JSONDecoder().decode(Response.self, from: Data(json.utf8))

        case .failure(let error):
            throw error

        case nil:
            throw NetworkResponseError.notFound(path)
        }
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
}
