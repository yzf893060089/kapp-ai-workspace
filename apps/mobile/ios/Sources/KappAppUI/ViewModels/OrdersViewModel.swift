#if canImport(SwiftUI)
import Foundation
import KappCore

@MainActor
public final class OrdersViewModel: ObservableObject {
    @Published public var orders: [OrderView] = []
    @Published public var isLoading: Bool = false
    @Published public var busyOrderNo: String?
    @Published public var busySubscriptionNo: String?
    @Published public var errorMessage: String?
    @Published public var infoMessage: String?

    public init() {}

    public func loadData(session: FitnessSessionStore) async {
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }

        do {
            let client = session.makeTradeClient()
            async let pageTask = client.listOrders(orderStatus: nil, page: 1, pageSize: 30)
            async let membershipTask: Void = session.refreshMembership()
            let page = try await pageTask
            _ = await membershipTask
            self.orders = page.records
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    public func cancelOrder(_ orderNo: String, session: FitnessSessionStore) async {
        busyOrderNo = orderNo
        errorMessage = nil
        infoMessage = nil
        defer { busyOrderNo = nil }

        do {
            let result = try await session.makeTradeClient().cancelOrder(orderNo: orderNo)
            infoMessage = result.message ?? "订单 \(orderNo) 已取消"
            await loadData(session: session)
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    public func syncOrderStatus(_ orderNo: String, session: FitnessSessionStore) async {
        busyOrderNo = orderNo
        errorMessage = nil
        infoMessage = nil
        defer { busyOrderNo = nil }

        do {
            let result = try await session.makeTradeClient().syncOrderStatus(orderNo: orderNo)
            infoMessage = result.message ?? "订单状态已刷新：\(result.orderStatus.chineseLabel)"
            await loadData(session: session)
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    public func cancelSubscription(_ subscriptionNo: String, session: FitnessSessionStore) async {
        busySubscriptionNo = subscriptionNo
        errorMessage = nil
        infoMessage = nil
        defer { busySubscriptionNo = nil }

        do {
            _ = try await session.makeTradeClient().cancelSubscription(
                subscriptionNo: subscriptionNo,
                reason: "iOS 用户主动取消自动续费"
            )
            infoMessage = "已取消自动续费，当前已购买周期内的 VIP 权益仍继续保留"
            await loadData(session: session)
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
#endif
