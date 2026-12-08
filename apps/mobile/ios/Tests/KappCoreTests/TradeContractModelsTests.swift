import XCTest
@testable import KappCore

final class TradeContractModelsTests: XCTestCase {
    func testMoneyFormatterFormatsIntegerCentsWithoutFloatDrift() {
        XCTAssertEqual(MoneyFormatter.format(cents: 0), "¥0.00")
        XCTAssertEqual(MoneyFormatter.format(cents: 99), "¥0.99")
        XCTAssertEqual(MoneyFormatter.format(cents: 1990), "¥19.90")
        XCTAssertEqual(MoneyFormatter.format(cents: 19800, currency: "cny"), "¥198.00")
        XCTAssertEqual(MoneyFormatter.format(cents: -500, currency: "USD"), "-$5.00")
        XCTAssertEqual(MoneyFormatter.format(cents: 1234, currency: "EUR"), "EUR 12.34")
    }

    func testJSONValuePreservesBoolVsIntDistinction() throws {
        let json = """
        {"sandbox": true, "retry": false, "amountCents": 1, "ratio": 1.5, "note": null}
        """
        let data = try XCTUnwrap(json.data(using: .utf8))
        let decoded = try JSONDecoder().decode([String: JSONValue].self, from: data)

        XCTAssertEqual(decoded["sandbox"], .bool(true))
        XCTAssertEqual(decoded["retry"], .bool(false))
        XCTAssertEqual(decoded["amountCents"], .int(1))
        XCTAssertEqual(decoded["ratio"], .double(1.5))
        XCTAssertEqual(decoded["note"], .null)
    }

    func testDecodeServerCatalogAndCheckoutResponses() throws {
        let catalogJSON = """
        {
          "code": "OK",
          "message": "success",
          "timestamp": "2026-12-08T23:00:00",
          "data": {
            "clientPlatform": "IOS",
            "userId": "u-1001",
            "plans": [
              {
                "planCode": "VIP_MONTHLY_AUTO",
                "planName": "连续包月会员",
                "description": "首月特惠",
                "billingMode": "AUTO_RENEW",
                "periodType": "MONTHLY",
                "durationDays": 31,
                "listPriceCents": 2800,
                "displayPriceCents": 1500,
                "renewPriceCents": 2200,
                "currency": "CNY",
                "eligibleForIntroPrice": true,
                "availableChannels": [
                  {
                    "channel": "APPLE_IAP",
                    "displayName": "Apple 应用内购",
                    "externalProductId": "com.kapp.vip.monthly.auto",
                    "externalBasePlanId": null,
                    "externalOfferId": "intro_month_15",
                    "payablePriceCents": 1500,
                    "currency": "CNY",
                    "supportsAutoRenew": true
                  }
                ]
              }
            ],
            "channels": [
              {
                "channel": "APPLE_IAP",
                "displayName": "Apple 应用内购",
                "supportsAutoRenew": true,
                "sandboxMode": true
              }
            ]
          }
        }
        """
        let response = try JSONDecoder().decode(
            ApiResponse<CatalogView>.self,
            from: XCTUnwrap(catalogJSON.data(using: .utf8))
        )
        XCTAssertTrue(response.isSuccess)
        let catalog = try XCTUnwrap(response.data)
        XCTAssertEqual(catalog.clientPlatform, "IOS")
        XCTAssertEqual(catalog.plans.count, 1)
        XCTAssertEqual(catalog.plans[0].billingMode, .autoRenew)
        XCTAssertEqual(catalog.plans[0].availableChannels[0].channel, .appleIap)
        XCTAssertEqual(catalog.plans[0].availableChannels[0].payablePriceCents, 1500)
    }

    func testDecodeCheckoutResultAndMembershipAndOrderPage() throws {
        let checkoutJSON = """
        {
          "code": "OK",
          "message": "success",
          "timestamp": "2026-12-08T23:05:00",
          "data": {
            "order": {
              "orderNo": "ORD202612080001",
              "planCode": "VIP_MONTHLY_AUTO",
              "planName": "连续包月会员",
              "billingMode": "AUTO_RENEW",
              "periodType": "MONTHLY",
              "durationDays": 31,
              "orderType": "INITIAL_PURCHASE",
              "channel": "APPLE_IAP",
              "amountCents": 1500,
              "currency": "CNY",
              "orderStatus": "PENDING_PAY",
              "channelTradeNo": null,
              "paidAt": null,
              "expireAt": "2026-12-08T23:35:00",
              "closedAt": null,
              "createdAt": "2026-12-08T23:05:00"
            },
            "introOfferApplied": true,
            "deduplicated": false,
            "channelCheckoutPayload": {
              "productId": "com.kapp.vip.monthly.auto",
              "sandbox": true,
              "amountCents": 1500
            }
          }
        }
        """
        let checkoutResp = try JSONDecoder().decode(
            ApiResponse<CheckoutResult>.self,
            from: XCTUnwrap(checkoutJSON.data(using: .utf8))
        )
        let result = try XCTUnwrap(checkoutResp.data)
        XCTAssertEqual(result.order.orderStatus, .pendingPay)
        XCTAssertTrue(result.introOfferApplied)
        XCTAssertEqual(result.channelCheckoutPayload["productId"], .string("com.kapp.vip.monthly.auto"))
        XCTAssertEqual(result.channelCheckoutPayload["sandbox"], .bool(true))

        let membershipJSON = """
        {
          "code": "OK",
          "message": "success",
          "data": {
            "userId": "u-1001",
            "vip": true,
            "vipLevel": "PRO",
            "entitlementStatus": "ACTIVE",
            "effectiveStartAt": "2026-12-08T00:00:00",
            "effectiveEndAt": "2027-01-08T00:00:00",
            "remainingDays": 31,
            "totalDaysGranted": 31,
            "subscriptions": []
          }
        }
        """
        let membershipResp = try JSONDecoder().decode(
            ApiResponse<MembershipView>.self,
            from: XCTUnwrap(membershipJSON.data(using: .utf8))
        )
        XCTAssertEqual(membershipResp.data?.remainingDays, 31)
        XCTAssertEqual(membershipResp.data?.entitlementStatus, .active)

        let pageJSON = """
        {
          "code": "OK",
          "message": "success",
          "data": {
            "records": [],
            "total": 0,
            "page": 1,
            "pageSize": 20
          }
        }
        """
        let pageResp = try JSONDecoder().decode(
            ApiResponse<PageResult<OrderView>>.self,
            from: XCTUnwrap(pageJSON.data(using: .utf8))
        )
        XCTAssertEqual(pageResp.data?.pageSize, 20)
    }
}
