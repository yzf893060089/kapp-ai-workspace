import XCTest
@testable import KappCore

private final class MockHTTPTransport: HTTPTransport, @unchecked Sendable {
    var capturedRequests: [URLRequest] = []
    var stubbedData: Data = Data()
    var stubbedStatusCode: Int = 200

    func data(for request: URLRequest) async throws -> (Data, URLResponse) {
        capturedRequests.append(request)
        let response = HTTPURLResponse(
            url: request.url!,
            statusCode: stubbedStatusCode,
            httpVersion: "HTTP/1.1",
            headerFields: nil
        )!
        return (stubbedData, response)
    }
}

final class CappTradeEndpointTests: XCTestCase {
    func testPublicEndpointAllowsEmptySessionAndSetsIOSPlatformHeader() throws {
        let request = try CappTradeEndpoint.listPlans.makeURLRequest(
            config: .localDefault,
            session: ClientSession()
        )
        XCTAssertEqual(request.httpMethod, "GET")
        XCTAssertEqual(request.url?.absoluteString, "http://127.0.0.1:8080/api/capp/v1/plans")
        XCTAssertEqual(request.value(forHTTPHeaderField: "X-Client-Platform"), "IOS")
        XCTAssertNil(request.value(forHTTPHeaderField: "X-User-Id"))
    }

    func testAuthenticatedEndpointRequiresUserSession() {
        XCTAssertThrowsError(
            try CappTradeEndpoint.getMembership.makeURLRequest(
                config: .localDefault,
                session: ClientSession(userId: "   ")
            )
        ) { error in
            XCTAssertEqual(error as? ApiError, .missingUserSession)
        }
    }

    func testListOrdersBuildsQueryItemsAndCheckoutSerializesBody() throws {
        let session = ClientSession(userId: "u-1001", userNickname: "Alice")

        let listReq = try CappTradeEndpoint.listOrders(orderStatus: .paid, page: 2, pageSize: 10)
            .makeURLRequest(config: .localDefault, session: session)
        let urlString = try XCTUnwrap(listReq.url?.absoluteString)
        XCTAssertTrue(urlString.contains("/api/capp/v1/orders?"))
        XCTAssertTrue(urlString.contains("orderStatus=PAID"))
        XCTAssertTrue(urlString.contains("page=2"))
        XCTAssertTrue(urlString.contains("pageSize=10"))
        XCTAssertEqual(listReq.value(forHTTPHeaderField: "X-User-Id"), "u-1001")
        XCTAssertEqual(listReq.value(forHTTPHeaderField: "X-User-Nickname"), "Alice")

        let checkoutReq = try CappTradeEndpoint.checkout(
            CheckoutRequest(
                planCode: "VIP_MONTHLY",
                channel: .appleIap,
                idempotencyKey: "idem-001"
            )
        ).makeURLRequest(config: .localDefault, session: session)

        XCTAssertEqual(checkoutReq.httpMethod, "POST")
        XCTAssertEqual(checkoutReq.value(forHTTPHeaderField: "Content-Type"), "application/json")
        let body = try XCTUnwrap(checkoutReq.httpBody)
        let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(json["planCode"] as? String, "VIP_MONTHLY")
        XCTAssertEqual(json["channel"] as? String, "APPLE_IAP")
        XCTAssertEqual(json["idempotencyKey"] as? String, "idem-001")
    }

    func testClientExecutesSuccessAndHandlesBusinessAndHTTPErrors() async throws {
        let transport = MockHTTPTransport()
        let client = CappTradeClient(
            config: .localDefault,
            sessionProvider: StaticClientSessionProvider(session: ClientSession(userId: "u-1001")),
            transport: transport
        )

        transport.stubbedStatusCode = 200
        transport.stubbedData = Data(
            """
            {
              "code": "OK",
              "message": "success",
              "data": [
                {
                  "channel": "APPLE_IAP",
                  "displayName": "Apple IAP",
                  "supportsAutoRenew": true,
                  "sandboxMode": true
                }
              ]
            }
            """.utf8
        )
        let channels = try await client.listChannels()
        XCTAssertEqual(channels.count, 1)
        XCTAssertEqual(channels[0].channel, .appleIap)

        transport.stubbedStatusCode = 400
        transport.stubbedData = Data(
            """
            {
              "code": "PLATFORM_CHANNEL_NOT_ALLOWED",
              "message": "当前客户端平台(IOS)不允许使用渠道: ALIPAY",
              "data": null
            }
            """.utf8
        )
        do {
            _ = try await client.getMembership()
            XCTFail("Expected ApiError.businessError")
        } catch let error as ApiError {
            XCTAssertEqual(
                error,
                .businessError(
                    code: "PLATFORM_CHANNEL_NOT_ALLOWED",
                    message: "当前客户端平台(IOS)不允许使用渠道: ALIPAY"
                )
            )
        }

        transport.stubbedStatusCode = 500
        transport.stubbedData = Data("Internal Server Error".utf8)
        do {
            _ = try await client.getMembership()
            XCTFail("Expected ApiError.httpError")
        } catch let error as ApiError {
            XCTAssertEqual(error, .httpError(statusCode: 500, body: "Internal Server Error"))
        }
    }
}
