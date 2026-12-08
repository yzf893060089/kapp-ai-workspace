#if canImport(SwiftUI)
import Foundation
import KappCore
import SwiftUI

public enum FitTab: Hashable, Sendable {
    case home
    case courses
    case membership
    case profile
}

public struct DemoAccountPreset: Identifiable, Hashable, Sendable {
    public var id: String { userId }
    public let userId: String
    public let nickname: String
    public let tagline: String

    public static let presets: [DemoAccountPreset] = [
        DemoAccountPreset(
            userId: "u_ios_fit_01",
            nickname: "健身新用户",
            tagline: "普通新账号 · 连续包期享首期特惠价"
        ),
        DemoAccountPreset(
            userId: "u_1003",
            nickname: "Apple 年卡老会员",
            tagline: "后端预置数据 · 已激活 Apple IAP 年卡订阅"
        ),
        DemoAccountPreset(
            userId: "u_ios_fit_02",
            nickname: "测试账号 B",
            tagline: "用于切换账号验证多用户会员状态隔离"
        )
    ]
}

@MainActor
public final class FitnessSessionStore: ObservableObject {
    @Published public var userId: String
    @Published public var userNickname: String
    @Published public var baseURLString: String
    @Published public var allowSandboxFallback: Bool = true

    @Published public var membership: MembershipView?
    @Published public var isLoadingMembership: Bool = false
    @Published public var lastSyncError: String?

    @Published public var selectedTab: FitTab = .home
    @Published public var showPaywallSheet: Bool = false

    private let sessionProvider: MutableClientSessionProvider
    private let defaultConfig: ApiConfig

    public init(config: ApiConfig = .localDefault) {
        let initialUser = DemoAccountPreset.presets[0]
        self.defaultConfig = config
        self.userId = initialUser.userId
        self.userNickname = initialUser.nickname
        self.baseURLString = config.baseURL.absoluteString
        self.sessionProvider = MutableClientSessionProvider(
            session: ClientSession(userId: initialUser.userId, userNickname: initialUser.nickname)
        )
    }

    public var isVip: Bool {
        membership?.vip == true
    }

    public var activeConfig: ApiConfig {
        let trimmed = baseURLString.trimmingCharacters(in: .whitespacesAndNewlines)
        if let url = URL(string: trimmed), let scheme = url.scheme, !scheme.isEmpty {
            return ApiConfig(baseURL: url, timeoutInterval: defaultConfig.timeoutInterval)
        }
        return defaultConfig
    }

    public func makeTradeClient() -> CappTradeClient {
        syncProvider()
        return CappTradeClient(
            config: activeConfig,
            sessionProvider: sessionProvider
        )
    }

    public func makePurchaseCoordinator() -> MembershipPurchaseCoordinator {
        MembershipPurchaseCoordinator(
            api: makeTradeClient(),
            iapBridge: StoreKit2IAPBridge(allowSandboxFallback: allowSandboxFallback)
        )
    }

    public func refreshMembership() async {
        isLoadingMembership = true
        lastSyncError = nil
        defer { isLoadingMembership = false }

        do {
            let client = makeTradeClient()
            membership = try await client.getMembership()
        } catch {
            lastSyncError = error.localizedDescription
        }
    }

    public func switchUser(userId: String, nickname: String) async {
        let cleanId = userId.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanId.isEmpty else { return }
        self.userId = cleanId
        self.userNickname = nickname.trimmingCharacters(in: .whitespacesAndNewlines)
        self.membership = nil
        syncProvider()
        await refreshMembership()
    }

    public func applyBaseURLAndRefresh() async {
        baseURLString = baseURLString.trimmingCharacters(in: .whitespacesAndNewlines)
        await refreshMembership()
    }

    private func syncProvider() {
        sessionProvider.updateSession(
            ClientSession(userId: userId, userNickname: userNickname)
        )
    }
}
#endif
