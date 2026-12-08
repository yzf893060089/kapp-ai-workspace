import Foundation

/// Runtime API configuration for the iOS client.
public struct ApiConfig: Sendable, Equatable {
    public static let clientPlatform = "IOS"
    public static let headerUserId = "X-User-Id"
    public static let headerUserNickname = "X-User-Nickname"
    public static let headerClientPlatform = "X-Client-Platform"

    public let baseURL: URL
    public let timeoutInterval: TimeInterval

    public init(baseURL: URL, timeoutInterval: TimeInterval = 15) {
        self.baseURL = baseURL
        self.timeoutInterval = timeoutInterval
    }

    public static let localDefault = ApiConfig(
        baseURL: URL(string: "http://127.0.0.1:8080")!,
        timeoutInterval: 15
    )
}
