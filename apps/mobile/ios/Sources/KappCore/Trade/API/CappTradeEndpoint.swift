import Foundation

/// Type-safe endpoint definitions for `/api/capp/v1/**` on iOS.
public enum CappTradeEndpoint: Sendable {
    case listPlans
    case listChannels
    case getMembership
    case listOrders(orderStatus: OrderStatus? = nil, page: Int = 1, pageSize: Int = 20)
    case checkout(CheckoutRequest)
    case getOrderDetail(orderNo: String)
    case cancelOrder(orderNo: String)
    case syncOrderStatus(orderNo: String)
    case verifyAppleIap(VerifyAppleRequest)
    case restoreIap(RestoreIapRequest)
    case cancelSubscription(subscriptionNo: String, request: CancelSubscriptionRequest)

    public var method: String {
        switch self {
        case .listPlans, .listChannels, .getMembership, .listOrders, .getOrderDetail:
            return "GET"
        case .checkout, .cancelOrder, .syncOrderStatus, .verifyAppleIap, .restoreIap, .cancelSubscription:
            return "POST"
        }
    }

    public var requiresUser: Bool {
        switch self {
        case .listPlans, .listChannels:
            return false
        case .getMembership, .listOrders, .checkout, .getOrderDetail,
             .cancelOrder, .syncOrderStatus, .verifyAppleIap, .restoreIap, .cancelSubscription:
            return true
        }
    }

    public var path: String {
        switch self {
        case .listPlans:
            return "/api/capp/v1/plans"
        case .listChannels:
            return "/api/capp/v1/channels"
        case .getMembership:
            return "/api/capp/v1/membership"
        case .listOrders, .checkout:
            return "/api/capp/v1/orders"
        case .getOrderDetail(let orderNo):
            return "/api/capp/v1/orders/\(Self.encodePathSegment(orderNo))"
        case .cancelOrder(let orderNo):
            return "/api/capp/v1/orders/\(Self.encodePathSegment(orderNo))/cancel"
        case .syncOrderStatus(let orderNo):
            return "/api/capp/v1/orders/\(Self.encodePathSegment(orderNo))/sync-status"
        case .verifyAppleIap:
            return "/api/capp/v1/iap/apple/verify"
        case .restoreIap:
            return "/api/capp/v1/iap/restore"
        case .cancelSubscription(let subscriptionNo, _):
            return "/api/capp/v1/subscriptions/\(Self.encodePathSegment(subscriptionNo))/cancel"
        }
    }

    public var queryItems: [URLQueryItem] {
        switch self {
        case .listOrders(let orderStatus, let page, let pageSize):
            var items = [
                URLQueryItem(name: "page", value: String(page)),
                URLQueryItem(name: "pageSize", value: String(pageSize))
            ]
            if let orderStatus {
                items.insert(URLQueryItem(name: "orderStatus", value: orderStatus.rawValue), at: 0)
            }
            return items
        default:
            return []
        }
    }

    public func makeURLRequest(config: ApiConfig, session: ClientSession) throws -> URLRequest {
        if requiresUser && session.trimmedUserId == nil {
            throw ApiError.missingUserSession
        }

        guard var components = URLComponents(url: config.baseURL, resolvingAgainstBaseURL: false) else {
            throw ApiError.invalidURL(config.baseURL.absoluteString)
        }

        let basePath = components.percentEncodedPath == "/" ? "" : components.percentEncodedPath
        components.percentEncodedPath = basePath + path
        if !queryItems.isEmpty {
            components.queryItems = queryItems
        }

        guard let url = components.url else {
            throw ApiError.invalidURL(path)
        }

        var request = URLRequest(url: url, timeoutInterval: config.timeoutInterval)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue(ApiConfig.clientPlatform, forHTTPHeaderField: ApiConfig.headerClientPlatform)

        if let userId = session.trimmedUserId {
            request.setValue(userId, forHTTPHeaderField: ApiConfig.headerUserId)
        }
        if let nickname = session.userNickname?.trimmingCharacters(in: .whitespacesAndNewlines),
           !nickname.isEmpty {
            request.setValue(nickname, forHTTPHeaderField: ApiConfig.headerUserNickname)
        }

        if let bodyData = try encodedBody() {
            request.httpBody = bodyData
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }

        return request
    }

    private func encodedBody() throws -> Data? {
        let encoder = JSONEncoder()
        switch self {
        case .checkout(let payload):
            return try encoder.encode(payload)
        case .verifyAppleIap(let payload):
            return try encoder.encode(payload)
        case .restoreIap(let payload):
            return try encoder.encode(payload)
        case .cancelSubscription(_, let payload):
            return try encoder.encode(payload)
        case .listPlans, .listChannels, .getMembership, .listOrders,
             .getOrderDetail, .cancelOrder, .syncOrderStatus:
            return nil
        }
    }

    private static func encodePathSegment(_ segment: String) -> String {
        var allowed = CharacterSet.urlPathAllowed
        allowed.remove(charactersIn: "/")
        return segment.addingPercentEncoding(withAllowedCharacters: allowed) ?? segment
    }
}
