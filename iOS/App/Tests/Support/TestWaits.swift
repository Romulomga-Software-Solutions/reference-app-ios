import CoreKitTesting
import Foundation
import Testing

/// Waits until `condition` holds (CoreKitTesting's `eventually`, counted in turns of the main actor, not read off the
/// clock), and records a failure at the caller when it never does: a `waitUntil` is usually the precondition for a
/// `release()` or a `cancel()`, and going on silently hangs the test on a gate.
@MainActor
func waitUntil(
    timeout: Duration = .seconds(5),
    sourceLocation: SourceLocation = #_sourceLocation,
    _ condition: @MainActor () -> Bool
) async {
    guard await eventually(timeout: timeout, condition) else {
        Issue.record("waitUntil gave up before the condition held", sourceLocation: sourceLocation)
        return
    }
}

/// True when `condition` held on every turn for `timeout` worth of turns: for "this never happens" (a read that must
/// not start, a stream that must not read again), instead of a count of `Task.yield()`.
@MainActor
func holdsThroughout(timeout: Duration, _ condition: @MainActor () -> Bool) async -> Bool {
    !(await eventually(timeout: timeout) { !condition() })
}
