import Foundation

/// Current authenticated C-end user identity sent via request headers.
public struct ClientSession: Sendable, Equatable {
    public let userId: String?
    public let userNickname: String?

    public init(userId: String? = nil, userNickname: String? = nil) {
        self.userId = userId
        self.userNickname = userNickname
    }

    public var trimmedUserId: String? {
        guard let trimmed = userId?.trimmingCharacters(in: .whitespacesAndNewlines),
              !trimmed.isEmpty else {
            return nil
        }
        return trimmed
    }
}

/// Supplies the current user session for outgoing API requests.
public protocol ClientSessionProvider: Sendable {
    func currentSession() -> ClientSession
}

/// Fixed session provider intended for previews, local sandbox, and unit tests.
public struct StaticClientSessionProvider: ClientSessionProvider {
    private let session: ClientSession

    public init(session: ClientSession) {
        self.session = session
    }

    public func currentSession() -> ClientSession {
        session
    }
}

/// Thread-safe mutable session provider used by the interactive UI to switch demo users at runtime.
public final class MutableClientSessionProvider: ClientSessionProvider, @unchecked Sendable {
    private let lock = NSLock()
    private var session: ClientSession

    public init(session: ClientSession) {
        self.session = session
    }

    public func currentSession() -> ClientSession {
        lock.lock()
        defer { lock.unlock() }
        return session
    }

    public func updateSession(_ session: ClientSession) {
        lock.lock()
        self.session = session
        lock.unlock()
    }
}
