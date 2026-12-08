import Foundation

/// Outcome of a completed membership card purchase and Apple IAP verification flow.
public struct PurchaseOutcome: Sendable, Equatable {
    public let checkout: CheckoutResult
    public let verifiedOrder: OrderView
    public let membership: MembershipView

    public init(checkout: CheckoutResult, verifiedOrder: OrderView, membership: MembershipView) {
        self.checkout = checkout
        self.verifiedOrder = verifiedOrder
        self.membership = membership
    }
}

/// Pure Sendable coordinator orchestrating the full C-end purchase & restore lifecycle:
/// `POST /orders` -> `AppleIAPBridge.purchase` -> `POST /iap/apple/verify` -> `GET /membership`.
public struct MembershipPurchaseCoordinator: Sendable {
    private let api: CappTradeAPI
    private let iapBridge: AppleIAPBridge

    public init(api: CappTradeAPI, iapBridge: AppleIAPBridge) {
        self.api = api
        self.iapBridge = iapBridge
    }

    public func purchasePlan(
        _ plan: PlanView,
        idempotencyKey: String = UUID().uuidString
    ) async throws -> PurchaseOutcome {
        let fallbackProductId = plan.availableChannels
            .first(where: { $0.channel == .appleIap })?
            .externalProductId

        let checkout = try await api.checkout(
            CheckoutRequest(
                planCode: plan.planCode,
                channel: .appleIap,
                idempotencyKey: idempotencyKey,
                remark: "iOS KappFit Purchase"
            )
        )

        guard let productId = checkout.channelCheckoutPayload["productId"]?.stringValue ?? fallbackProductId,
              !productId.isEmpty else {
            throw AppleIAPError.verificationFailed("未找到匹配的 Apple 内购商品 ID（\(plan.planCode)）")
        }

        let appAccountToken = checkout.channelCheckoutPayload["appAccountToken"]?.stringValue
            ?? checkout.order.orderNo

        let receipt = try await iapBridge.purchase(
            productId: productId,
            appAccountToken: appAccountToken
        )

        let verifiedOrder = try await api.verifyAppleIap(
            VerifyAppleRequest(
                orderNo: checkout.order.orderNo,
                productId: receipt.productId,
                transactionId: receipt.transactionId,
                originalTransactionId: receipt.originalTransactionId,
                signedTransactionInfo: receipt.signedTransactionInfo
            )
        )

        let membership = try await api.getMembership()
        return PurchaseOutcome(
            checkout: checkout,
            verifiedOrder: verifiedOrder,
            membership: membership
        )
    }

    public func restorePurchases() async throws -> RestoreResult {
        let receipt = try await iapBridge.restoreLatestTransaction()
        return try await api.restoreIap(
            RestoreIapRequest(
                channel: .appleIap,
                externalAgreementOrToken: receipt?.originalTransactionId
            )
        )
    }
}
