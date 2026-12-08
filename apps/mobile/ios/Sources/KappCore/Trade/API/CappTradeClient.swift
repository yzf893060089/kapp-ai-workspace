import Foundation

/// Minimal Sendable HTTP transport abstraction for URLSession and test doubles.
public protocol HTTPTransport: Sendable {
    func data(for request: URLRequest) async throws -> (Data, URLResponse)
}

extension URLSession: HTTPTransport {}

/// C-end Trade Center client contract aligned with `/api/capp/v1/**`.
public protocol CappTradeAPI: Sendable {
    func listPlans() async throws -> CatalogView
    func listChannels() async throws -> [ChannelView]
    func getMembership() async throws -> MembershipView
    func listOrders(orderStatus: OrderStatus?, page: Int, pageSize: Int) async throws -> PageResult<OrderView>
    func checkout(_ request: CheckoutRequest) async throws -> CheckoutResult
    func getOrderDetail(orderNo: String) async throws -> OrderView
    func cancelOrder(orderNo: String) async throws -> PaySyncResult
    func syncOrderStatus(orderNo: String) async throws -> PaySyncResult
    func verifyAppleIap(_ request: VerifyAppleRequest) async throws -> OrderView
    func restoreIap(_ request: RestoreIapRequest) async throws -> RestoreResult
    func cancelSubscription(subscriptionNo: String, reason: String?) async throws -> SubscriptionView
}

public final class CappTradeClient: CappTradeAPI {
    private let config: ApiConfig
    private let sessionProvider: ClientSessionProvider
    private let transport: HTTPTransport
    private let decoder: JSONDecoder

    public init(
        config: ApiConfig = .localDefault,
        sessionProvider: ClientSessionProvider = StaticClientSessionProvider(session: ClientSession()),
        transport: HTTPTransport = URLSession.shared
    ) {
        self.config = config
        self.sessionProvider = sessionProvider
        self.transport = transport
        self.decoder = JSONDecoder()
    }

    public func listPlans() async throws -> CatalogView {
        try await execute(.listPlans)
    }

    public func listChannels() async throws -> [ChannelView] {
        try await execute(.listChannels)
    }

    public func getMembership() async throws -> MembershipView {
        try await execute(.getMembership)
    }

    public func listOrders(
        orderStatus: OrderStatus? = nil,
        page: Int = 1,
        pageSize: Int = 20
    ) async throws -> PageResult<OrderView> {
        try await execute(.listOrders(orderStatus: orderStatus, page: page, pageSize: pageSize))
    }

    public func checkout(_ request: CheckoutRequest) async throws -> CheckoutResult {
        try await execute(.checkout(request))
    }

    public func getOrderDetail(orderNo: String) async throws -> OrderView {
        try await execute(.getOrderDetail(orderNo: orderNo))
    }

    public func cancelOrder(orderNo: String) async throws -> PaySyncResult {
        try await execute(.cancelOrder(orderNo: orderNo))
    }

    public func syncOrderStatus(orderNo: String) async throws -> PaySyncResult {
        try await execute(.syncOrderStatus(orderNo: orderNo))
    }

    public func verifyAppleIap(_ request: VerifyAppleRequest) async throws -> OrderView {
        try await execute(.verifyAppleIap(request))
    }

    public func restoreIap(_ request: RestoreIapRequest) async throws -> RestoreResult {
        try await execute(.restoreIap(request))
    }

    public func cancelSubscription(subscriptionNo: String, reason: String? = nil) async throws -> SubscriptionView {
        try await execute(.cancelSubscription(
            subscriptionNo: subscriptionNo,
            request: CancelSubscriptionRequest(reason: reason)
        ))
    }

    public func execute<T: Decodable & Sendable>(_ endpoint: CappTradeEndpoint) async throws -> T {
        let urlRequest = try endpoint.makeURLRequest(
            config: config,
            session: sessionProvider.currentSession()
        )

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await transport.data(for: urlRequest)
        } catch let apiError as ApiError {
            throw apiError
        } catch {
            throw ApiError.networkError(error.localizedDescription)
        }

        if let httpResponse = response as? HTTPURLResponse,
           !(200...299).contains(httpResponse.statusCode) {
            if let envelope = try? decoder.decode(ApiResponse<JSONValue>.self, from: data),
               !envelope.isSuccess {
                throw ApiError.businessError(code: envelope.code, message: envelope.message)
            }
            let bodyText = String(data: data, encoding: .utf8)
            throw ApiError.httpError(statusCode: httpResponse.statusCode, body: bodyText)
        }

        let envelope: ApiResponse<T>
        do {
            envelope = try decoder.decode(ApiResponse<T>.self, from: data)
        } catch {
            throw ApiError.decodingError(error.localizedDescription)
        }

        guard envelope.isSuccess else {
            throw ApiError.businessError(code: envelope.code, message: envelope.message)
        }

        guard let payload = envelope.data else {
            throw ApiError.emptyData
        }

        return payload
    }
}
