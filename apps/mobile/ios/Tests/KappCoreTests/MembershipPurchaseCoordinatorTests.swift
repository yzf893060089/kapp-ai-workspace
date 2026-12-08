import XCTest
@testable import KappCore

private final class MockTradeAPI: CappTradeAPI, @unchecked Sendable {
    var capturedCheckoutRequest: CheckoutRequest?
    var capturedVerifyRequest: VerifyAppleRequest?
    var capturedRestoreRequest: RestoreIapRequest?

    var stubbedCheckoutResult: CheckoutResult!
    var stubbedVerifiedOrder: OrderView!
    var stubbedMembership: MembershipView!
    var stubbedRestoreResult: RestoreResult!

    func listPlans() async throws -> CatalogView { fatalError("unused") }
    func listChannels() async throws -> [ChannelView] { fatalError("unused") }
    func getMembership() async throws -> MembershipView { stubbedMembership }
    func listOrders(orderStatus: OrderStatus?, page: Int, pageSize: Int) async throws -> PageResult<OrderView> { fatalError("unused") }

    func checkout(_ request: CheckoutRequest) async throws -> CheckoutResult {
        capturedCheckoutRequest = request
        return stubbedCheckoutResult
    }

    func getOrderDetail(orderNo: String) async throws -> OrderView { fatalError("unused") }
    func cancelOrder(orderNo: String) async throws -> PaySyncResult { fatalError("unused") }
    func syncOrderStatus(orderNo: String) async throws -> PaySyncResult { fatalError("unused") }

    func verifyAppleIap(_ request: VerifyAppleRequest) async throws -> OrderView {
        capturedVerifyRequest = request
        return stubbedVerifiedOrder
    }

    func restoreIap(_ request: RestoreIapRequest) async throws -> RestoreResult {
        capturedRestoreRequest = request
        return stubbedRestoreResult
    }

    func cancelSubscription(subscriptionNo: String, reason: String?) async throws -> SubscriptionView { fatalError("unused") }
}

private final class MockAppleIAPBridge: AppleIAPBridge, @unchecked Sendable {
    var capturedProductId: String?
    var capturedAppAccountToken: String?
    var stubbedPurchaseResult: Result<ApplePurchaseReceipt, Error>?
    var stubbedRestoreReceipt: ApplePurchaseReceipt?

    func purchase(productId: String, appAccountToken: String?) async throws -> ApplePurchaseReceipt {
        capturedProductId = productId
        capturedAppAccountToken = appAccountToken
        return try XCTUnwrap(stubbedPurchaseResult).get()
    }

    func restoreLatestTransaction() async throws -> ApplePurchaseReceipt? {
        stubbedRestoreReceipt
    }
}

final class MembershipPurchaseCoordinatorTests: XCTestCase {
    func testMutableClientSessionProviderUpdatesSessionSafely() {
        let provider = MutableClientSessionProvider(
            session: ClientSession(userId: "u_ios_fit_01", userNickname: "Newbie")
        )
        XCTAssertEqual(provider.currentSession().userId, "u_ios_fit_01")

        provider.updateSession(ClientSession(userId: "u_1003", userNickname: "VIP"))
        XCTAssertEqual(provider.currentSession().userId, "u_1003")
        XCTAssertEqual(provider.currentSession().userNickname, "VIP")
    }

    func testPurchasePlanExecutesCheckoutIapVerifyAndRefreshesMembership() async throws {
        let plan = try decodeSamplePlan()
        let api = MockTradeAPI()
        let iap = MockAppleIAPBridge()

        let pendingOrder = makeOrder(status: .pendingPay, channelTradeNo: nil)
        let paidOrder = makeOrder(status: .paid, channelTradeNo: "TX_99901")

        api.stubbedCheckoutResult = CheckoutResult(
            order: pendingOrder,
            introOfferApplied: true,
            deduplicated: false,
            channelCheckoutPayload: [
                "productId": .string("com.kapp.vip.month.auto"),
                "appAccountToken": .string("ORD202612080009")
            ]
        )
        api.stubbedVerifiedOrder = paidOrder
        api.stubbedMembership = makeVipMembership(userId: "u_ios_fit_01", remainingDays: 31)

        iap.stubbedPurchaseResult = .success(
            ApplePurchaseReceipt(
                productId: "com.kapp.vip.month.auto",
                transactionId: "TX_99901",
                originalTransactionId: "ORIG_88801",
                signedTransactionInfo: "header.payload.signature"
            )
        )

        let coordinator = MembershipPurchaseCoordinator(api: api, iapBridge: iap)
        let outcome = try await coordinator.purchasePlan(plan, idempotencyKey: "idem-ios-1")

        XCTAssertEqual(api.capturedCheckoutRequest?.planCode, "VIP_MONTH_AUTO")
        XCTAssertEqual(api.capturedCheckoutRequest?.channel, .appleIap)
        XCTAssertEqual(api.capturedCheckoutRequest?.idempotencyKey, "idem-ios-1")

        XCTAssertEqual(iap.capturedProductId, "com.kapp.vip.month.auto")
        XCTAssertEqual(iap.capturedAppAccountToken, "ORD202612080009")

        XCTAssertEqual(api.capturedVerifyRequest?.orderNo, "ORD202612080009")
        XCTAssertEqual(api.capturedVerifyRequest?.transactionId, "TX_99901")
        XCTAssertEqual(api.capturedVerifyRequest?.originalTransactionId, "ORIG_88801")
        XCTAssertEqual(api.capturedVerifyRequest?.signedTransactionInfo, "header.payload.signature")

        XCTAssertEqual(outcome.verifiedOrder.orderStatus, .paid)
        XCTAssertTrue(outcome.membership.vip)
        XCTAssertEqual(outcome.membership.remainingDays, 31)
    }

    func testPurchasePlanAbortsBeforeVerifyWhenUserCancelsStoreKitSheet() async throws {
        let plan = try decodeSamplePlan()
        let api = MockTradeAPI()
        let iap = MockAppleIAPBridge()

        api.stubbedCheckoutResult = CheckoutResult(
            order: makeOrder(status: .pendingPay, channelTradeNo: nil),
            introOfferApplied: false,
            deduplicated: false,
            channelCheckoutPayload: ["productId": .string("com.kapp.vip.month.auto")]
        )
        iap.stubbedPurchaseResult = .failure(AppleIAPError.userCancelled)

        let coordinator = MembershipPurchaseCoordinator(api: api, iapBridge: iap)
        do {
            _ = try await coordinator.purchasePlan(plan, idempotencyKey: "idem-cancel")
            XCTFail("Expected AppleIAPError.userCancelled")
        } catch let error as AppleIAPError {
            XCTAssertEqual(error, .userCancelled)
            XCTAssertNil(api.capturedVerifyRequest)
        }
    }

    func testRestorePurchasesForwardsOriginalTransactionIdToServer() async throws {
        let api = MockTradeAPI()
        let iap = MockAppleIAPBridge()
        iap.stubbedRestoreReceipt = ApplePurchaseReceipt(
            productId: "com.kapp.vip.year.auto",
            transactionId: "TX_2",
            originalTransactionId: "ORIG_YEAR_777",
            signedTransactionInfo: "jws"
        )
        api.stubbedRestoreResult = RestoreResult(
            restored: true,
            restoredSubscriptionCount: 1,
            membership: makeVipMembership(userId: "u_1003", remainingDays: 365),
            message: "恢复成功"
        )

        let coordinator = MembershipPurchaseCoordinator(api: api, iapBridge: iap)
        let result = try await coordinator.restorePurchases()

        XCTAssertEqual(api.capturedRestoreRequest?.channel, .appleIap)
        XCTAssertEqual(api.capturedRestoreRequest?.externalAgreementOrToken, "ORIG_YEAR_777")
        XCTAssertTrue(result.restored)
        XCTAssertEqual(result.restoredSubscriptionCount, 1)
    }

    // MARK: - Fixtures

    private func decodeSamplePlan() throws -> PlanView {
        let json = """
        {
          "planCode": "VIP_MONTH_AUTO",
          "planName": "连续包月 VIP",
          "description": "首月特惠",
          "billingMode": "AUTO_RENEW",
          "periodType": "MONTHLY",
          "durationDays": 31,
          "listPriceCents": 3000,
          "displayPriceCents": 1500,
          "renewPriceCents": 1900,
          "currency": "CNY",
          "eligibleForIntroPrice": true,
          "availableChannels": [
            {
              "channel": "APPLE_IAP",
              "displayName": "Apple 内购",
              "externalProductId": "com.kapp.vip.month.auto",
              "externalBasePlanId": null,
              "externalOfferId": "intro_month_15",
              "payablePriceCents": 1500,
              "currency": "CNY",
              "supportsAutoRenew": true
            }
          ]
        }
        """
        return try JSONDecoder().decode(PlanView.self, from: Data(json.utf8))
    }

    private func makeOrder(status: OrderStatus, channelTradeNo: String?) -> OrderView {
        OrderView(
            orderNo: "ORD202612080009",
            planCode: "VIP_MONTH_AUTO",
            planName: "连续包月 VIP",
            billingMode: .autoRenew,
            periodType: .monthly,
            durationDays: 31,
            orderType: .initialPurchase,
            channel: .appleIap,
            amountCents: 1500,
            currency: "CNY",
            orderStatus: status,
            channelTradeNo: channelTradeNo,
            paidAt: status == .paid ? "2026-12-08T23:20:00" : nil,
            expireAt: "2026-12-08T23:50:00",
            closedAt: nil,
            createdAt: "2026-12-08T23:19:00"
        )
    }

    private func makeVipMembership(userId: String, remainingDays: Int64) -> MembershipView {
        MembershipView(
            userId: userId,
            vip: true,
            vipLevel: "PRO",
            entitlementStatus: .active,
            effectiveStartAt: "2026-12-08T00:00:00",
            effectiveEndAt: "2027-01-08T00:00:00",
            remainingDays: remainingDays,
            totalDaysGranted: Int(remainingDays),
            subscriptions: []
        )
    }
}
