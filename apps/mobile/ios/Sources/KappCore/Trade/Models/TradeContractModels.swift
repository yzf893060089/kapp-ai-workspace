import Foundation

// MARK: - Contract Enums (aligned with contracts/trade-center-openapi.yaml)

public enum BillingMode: String, Codable, Equatable, Sendable {
    case oneTime = "ONE_TIME"
    case autoRenew = "AUTO_RENEW"

    public var chineseLabel: String {
        switch self {
        case .oneTime: return "单次购买"
        case .autoRenew: return "连续包期"
        }
    }
}

public enum PeriodType: String, Codable, Equatable, Sendable {
    case monthly = "MONTHLY"
    case quarterly = "QUARTERLY"
    case yearly = "YEARLY"

    public var chineseLabel: String {
        switch self {
        case .monthly: return "月卡"
        case .quarterly: return "季卡"
        case .yearly: return "年卡"
        }
    }

    public var unitLabel: String {
        switch self {
        case .monthly: return "月"
        case .quarterly: return "季"
        case .yearly: return "年"
        }
    }
}

public enum PaymentChannel: String, Codable, Equatable, Sendable {
    case alipay = "ALIPAY"
    case wechatPay = "WECHAT_PAY"
    case appleIap = "APPLE_IAP"
    case googlePlay = "GOOGLE_PLAY"
}

public enum OrderType: String, Codable, Equatable, Sendable {
    case initialPurchase = "INITIAL_PURCHASE"
    case autoRenewal = "AUTO_RENEWAL"
}

public enum OrderStatus: String, Codable, Equatable, Sendable {
    case pendingPay = "PENDING_PAY"
    case paid = "PAID"
    case closed = "CLOSED"
    case refunded = "REFUNDED"
    case partialRefunded = "PARTIAL_REFUNDED"
    case failed = "FAILED"

    public var chineseLabel: String {
        switch self {
        case .pendingPay: return "待支付"
        case .paid: return "已支付"
        case .closed: return "已关闭"
        case .refunded: return "已退款"
        case .partialRefunded: return "部分退款"
        case .failed: return "支付失败"
        }
    }
}

public enum SubscriptionStatus: String, Codable, Equatable, Sendable {
    case active = "ACTIVE"
    case gracePeriod = "GRACE_PERIOD"
    case cancelled = "CANCELLED"
    case expired = "EXPIRED"
    case revoked = "REVOKED"

    public var chineseLabel: String {
        switch self {
        case .active: return "生效中"
        case .gracePeriod: return "宽限期"
        case .cancelled: return "已取消"
        case .expired: return "已过期"
        case .revoked: return "已撤销"
        }
    }
}

public enum EntitlementStatus: String, Codable, Equatable, Sendable {
    case active = "ACTIVE"
    case expired = "EXPIRED"
    case revoked = "REVOKED"
}

// MARK: - Request DTOs

public struct CheckoutRequest: Encodable, Equatable, Sendable {
    public let planCode: String
    public let channel: PaymentChannel
    public let idempotencyKey: String
    public let returnUrl: String?
    public let remark: String?

    public init(
        planCode: String,
        channel: PaymentChannel,
        idempotencyKey: String,
        returnUrl: String? = nil,
        remark: String? = nil
    ) {
        self.planCode = planCode
        self.channel = channel
        self.idempotencyKey = idempotencyKey
        self.returnUrl = returnUrl
        self.remark = remark
    }
}

public struct VerifyAppleRequest: Encodable, Equatable, Sendable {
    public let orderNo: String
    public let productId: String?
    public let transactionId: String?
    public let originalTransactionId: String?
    public let signedTransactionInfo: String?

    public init(
        orderNo: String,
        productId: String? = nil,
        transactionId: String? = nil,
        originalTransactionId: String? = nil,
        signedTransactionInfo: String? = nil
    ) {
        self.orderNo = orderNo
        self.productId = productId
        self.transactionId = transactionId
        self.originalTransactionId = originalTransactionId
        self.signedTransactionInfo = signedTransactionInfo
    }
}

public struct RestoreIapRequest: Encodable, Equatable, Sendable {
    public let channel: PaymentChannel
    public let externalAgreementOrToken: String?

    public init(
        channel: PaymentChannel = .appleIap,
        externalAgreementOrToken: String? = nil
    ) {
        self.channel = channel
        self.externalAgreementOrToken = externalAgreementOrToken
    }
}

public struct CancelSubscriptionRequest: Encodable, Equatable, Sendable {
    public let reason: String?

    public init(reason: String? = nil) {
        self.reason = reason
    }
}

// MARK: - Response Views (aligned with apps/server ClientDtos.java)

public struct ChannelOptionView: Decodable, Equatable, Sendable {
    public let channel: PaymentChannel
    public let displayName: String
    public let externalProductId: String
    public let externalBasePlanId: String?
    public let externalOfferId: String?
    public let payablePriceCents: Int64
    public let currency: String
    public let supportsAutoRenew: Bool
}

public struct PlanView: Decodable, Equatable, Identifiable, Sendable {
    public var id: String { planCode }
    public let planCode: String
    public let planName: String
    public let description: String?
    public let billingMode: BillingMode
    public let periodType: PeriodType
    public let durationDays: Int
    public let listPriceCents: Int64
    public let displayPriceCents: Int64
    public let renewPriceCents: Int64?
    public let currency: String
    public let eligibleForIntroPrice: Bool
    public let availableChannels: [ChannelOptionView]
}

public struct ChannelView: Decodable, Equatable, Identifiable, Sendable {
    public var id: String { channel.rawValue }
    public let channel: PaymentChannel
    public let displayName: String
    public let supportsAutoRenew: Bool
    public let sandboxMode: Bool
}

public struct CatalogView: Decodable, Equatable, Sendable {
    public let clientPlatform: String
    public let userId: String?
    public let plans: [PlanView]
    public let channels: [ChannelView]
}

public struct SubscriptionView: Decodable, Equatable, Identifiable, Sendable {
    public var id: String { subscriptionNo }
    public let subscriptionNo: String
    public let planCode: String
    public let planName: String
    public let periodType: PeriodType
    public let channel: PaymentChannel
    public let status: SubscriptionStatus
    public let autoRenewEnabled: Bool
    public let currentPeriodStart: String
    public let currentPeriodEnd: String
    public let nextBillingAt: String?
    public let renewPriceCents: Int64
    public let currency: String
    public let renewalCount: Int
}

public struct MembershipView: Decodable, Equatable, Sendable {
    public let userId: String
    public let vip: Bool
    public let vipLevel: String?
    public let entitlementStatus: EntitlementStatus?
    public let effectiveStartAt: String?
    public let effectiveEndAt: String?
    public let remainingDays: Int64
    public let totalDaysGranted: Int
    public let subscriptions: [SubscriptionView]

    public init(
        userId: String,
        vip: Bool,
        vipLevel: String?,
        entitlementStatus: EntitlementStatus?,
        effectiveStartAt: String?,
        effectiveEndAt: String?,
        remainingDays: Int64,
        totalDaysGranted: Int,
        subscriptions: [SubscriptionView]
    ) {
        self.userId = userId
        self.vip = vip
        self.vipLevel = vipLevel
        self.entitlementStatus = entitlementStatus
        self.effectiveStartAt = effectiveStartAt
        self.effectiveEndAt = effectiveEndAt
        self.remainingDays = remainingDays
        self.totalDaysGranted = totalDaysGranted
        self.subscriptions = subscriptions
    }
}

public struct OrderView: Decodable, Equatable, Identifiable, Sendable {
    public var id: String { orderNo }
    public let orderNo: String
    public let planCode: String
    public let planName: String
    public let billingMode: BillingMode
    public let periodType: PeriodType
    public let durationDays: Int
    public let orderType: OrderType
    public let channel: PaymentChannel
    public let amountCents: Int64
    public let currency: String
    public let orderStatus: OrderStatus
    public let channelTradeNo: String?
    public let paidAt: String?
    public let expireAt: String
    public let closedAt: String?
    public let createdAt: String

    public init(
        orderNo: String,
        planCode: String,
        planName: String,
        billingMode: BillingMode,
        periodType: PeriodType,
        durationDays: Int,
        orderType: OrderType,
        channel: PaymentChannel,
        amountCents: Int64,
        currency: String,
        orderStatus: OrderStatus,
        channelTradeNo: String?,
        paidAt: String?,
        expireAt: String,
        closedAt: String?,
        createdAt: String
    ) {
        self.orderNo = orderNo
        self.planCode = planCode
        self.planName = planName
        self.billingMode = billingMode
        self.periodType = periodType
        self.durationDays = durationDays
        self.orderType = orderType
        self.channel = channel
        self.amountCents = amountCents
        self.currency = currency
        self.orderStatus = orderStatus
        self.channelTradeNo = channelTradeNo
        self.paidAt = paidAt
        self.expireAt = expireAt
        self.closedAt = closedAt
        self.createdAt = createdAt
    }
}

public struct CheckoutResult: Decodable, Equatable, Sendable {
    public let order: OrderView
    public let introOfferApplied: Bool
    public let deduplicated: Bool
    public let channelCheckoutPayload: [String: JSONValue]

    public init(
        order: OrderView,
        introOfferApplied: Bool,
        deduplicated: Bool,
        channelCheckoutPayload: [String: JSONValue]
    ) {
        self.order = order
        self.introOfferApplied = introOfferApplied
        self.deduplicated = deduplicated
        self.channelCheckoutPayload = channelCheckoutPayload
    }
}

public struct PaySyncResult: Decodable, Equatable, Sendable {
    public let orderNo: String
    public let orderStatus: OrderStatus
    public let remoteChannelStatus: String?
    public let syncedToPaid: Bool
    public let message: String?
}

public struct RestoreResult: Decodable, Equatable, Sendable {
    public let restored: Bool
    public let restoredSubscriptionCount: Int
    public let membership: MembershipView?
    public let message: String?

    public init(
        restored: Bool,
        restoredSubscriptionCount: Int,
        membership: MembershipView?,
        message: String?
    ) {
        self.restored = restored
        self.restoredSubscriptionCount = restoredSubscriptionCount
        self.membership = membership
        self.message = message
    }
}

// MARK: - Money Formatting (integer cents only)

public enum MoneyFormatter {
    public static func format(cents: Int64, currency: String = "CNY") -> String {
        let sign = cents < 0 ? "-" : ""
        let absCents = cents == Int64.min ? UInt64(Int64.max) + 1 : UInt64(abs(cents))
        let major = absCents / 100
        let minor = absCents % 100
        let symbol: String
        switch currency.uppercased() {
        case "CNY":
            symbol = "¥"
        case "USD":
            symbol = "$"
        default:
            symbol = "\(currency.uppercased()) "
        }
        return String(format: "%@%@%llu.%02llu", sign, symbol, major, minor)
    }
}
