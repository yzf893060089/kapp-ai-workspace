#if canImport(SwiftUI)
import KappCore
import SwiftUI

public struct OrderHistoryView: View {
    @ObservedObject var session: FitnessSessionStore
    @StateObject private var vm = OrdersViewModel()
    @State private var activeSection: OrderSection = .subscriptions
    @State private var pendingCancelSubscription: KappCore.SubscriptionView?

    private enum OrderSection: String, CaseIterable {
        case subscriptions = "连续包期订阅"
        case orders = "交易订单记录"
    }

    public init(session: FitnessSessionStore) {
        self.session = session
    }

    public var body: some View {
        VStack(spacing: 12) {
            Picker("记录类型", selection: $activeSection) {
                ForEach(OrderSection.allCases, id: \.self) { section in
                    Text(section.rawValue).tag(section)
                }
            }
            .pickerStyle(.segmented)
            .padding(.horizontal, 16)
            .padding(.top, 8)

            ScrollView {
                VStack(spacing: 12) {
                    statusBanners

                    if vm.isLoading && vm.orders.isEmpty {
                        ProgressView("加载交易记录...")
                            .tint(FitTheme.accentVolt)
                            .padding(.vertical, 36)
                    } else if activeSection == .subscriptions {
                        subscriptionsList
                    } else {
                        ordersList
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 20)
            }
        }
        .background(FitTheme.background.ignoresSafeArea())
        .navigationTitle("我的订单与订阅")
        .fitInlineNavigationTitle()
        .task(id: session.userId) {
            await vm.loadData(session: session)
        }
        .refreshable {
            await vm.loadData(session: session)
        }
        .alert(
            "确认取消自动续费？",
            isPresented: Binding(
                get: { pendingCancelSubscription != nil },
                set: { if !$0 { pendingCancelSubscription = nil } }
            )
        ) {
            Button("保留续费", role: .cancel) {
                pendingCancelSubscription = nil
            }
            Button("确认取消", role: .destructive) {
                if let sub = pendingCancelSubscription {
                    pendingCancelSubscription = nil
                    Task { await vm.cancelSubscription(sub.subscriptionNo, session: session) }
                }
            }
        } message: {
            if let sub = pendingCancelSubscription {
                Text("取消「\(sub.planName)」自动续费后，当前周期内的 VIP 会员权益仍然生效。")
            }
        }
    }

    @ViewBuilder
    private var statusBanners: some View {
        if let info = vm.infoMessage {
            HStack(spacing: 8) {
                Image(systemName: "checkmark.circle.fill")
                    .foregroundStyle(FitTheme.success)
                Text(info)
                    .font(.caption)
                    .foregroundStyle(FitTheme.textPrimary)
                Spacer()
            }
            .padding(12)
            .fitCard(highlighted: true, highlightColor: FitTheme.success)
        }

        if let err = vm.errorMessage {
            HStack(spacing: 8) {
                Image(systemName: "exclamationmark.triangle.fill")
                    .foregroundStyle(FitTheme.danger)
                Text(err)
                    .font(.caption)
                    .foregroundStyle(FitTheme.textPrimary)
                Spacer()
            }
            .padding(12)
            .fitCard(highlighted: true, highlightColor: FitTheme.danger)
        }
    }

    @ViewBuilder
    private var subscriptionsList: some View {
        let subs = session.membership?.subscriptions ?? []
        if subs.isEmpty {
            emptyState(
                symbol: "arrow.triangle.2.circlepath.circle",
                title: "暂无自动续费订阅",
                subtitle: "开通「连续包期」会员后，可在此查看续费周期与关闭自动续费。"
            )
        } else {
            ForEach(subs) { sub in
                SubscriptionCard(
                    sub: sub,
                    isBusy: vm.busySubscriptionNo == sub.subscriptionNo,
                    onCancelAutoRenew: {
                        pendingCancelSubscription = sub
                    }
                )
            }
        }
    }

    @ViewBuilder
    private var ordersList: some View {
        if vm.orders.isEmpty {
            emptyState(
                symbol: "tray",
                title: "暂无购买订单",
                subtitle: "前往「会员」页购买 VIP 会员卡后，订单流水会实时同步到这里。"
            )
        } else {
            ForEach(vm.orders) { order in
                OrderCard(
                    order: order,
                    isBusy: vm.busyOrderNo == order.orderNo,
                    onSync: {
                        Task { await vm.syncOrderStatus(order.orderNo, session: session) }
                    },
                    onCancel: {
                        Task { await vm.cancelOrder(order.orderNo, session: session) }
                    }
                )
            }
        }
    }

    private func emptyState(symbol: String, title: String, subtitle: String) -> some View {
        VStack(spacing: 10) {
            Image(systemName: symbol)
                .font(.largeTitle)
                .foregroundStyle(FitTheme.textMuted)
            Text(title)
                .font(.subheadline.weight(.bold))
                .foregroundStyle(FitTheme.textPrimary)
            Text(subtitle)
                .font(.caption)
                .foregroundStyle(FitTheme.textSecondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 34)
        .padding(.horizontal, 16)
        .fitCard()
    }
}

private struct SubscriptionCard: View {
    let sub: KappCore.SubscriptionView
    let isBusy: Bool
    let onCancelAutoRenew: () -> Void

    private var statusColor: Color {
        switch sub.status {
        case .active, .gracePeriod: return FitTheme.success
        case .cancelled: return FitTheme.warning
        case .expired, .revoked: return FitTheme.textMuted
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(sub.planName)
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(FitTheme.textPrimary)
                Spacer()
                FitStatusPill(title: sub.status.chineseLabel, foreground: statusColor)
            }

            Text("订阅号：\(sub.subscriptionNo)")
                .font(.caption2.monospaced())
                .foregroundStyle(FitTheme.textMuted)

            HStack {
                Text("当前周期：\(formatTimestamp(sub.currentPeriodEnd)) 到期")
                    .font(.caption)
                    .foregroundStyle(FitTheme.textSecondary)
                Spacer()
                Text("续费 \(MoneyFormatter.format(cents: sub.renewPriceCents, currency: sub.currency))")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(FitTheme.vipGold)
            }

            if sub.status == .active && sub.autoRenewEnabled {
                HStack {
                    if let nextBilling = sub.nextBillingAt {
                        Text("下次扣款：\(formatTimestamp(nextBilling))")
                            .font(.caption2)
                            .foregroundStyle(FitTheme.textMuted)
                    }
                    Spacer()
                    Button(role: .destructive, action: onCancelAutoRenew) {
                        if isBusy {
                            ProgressView().controlSize(.small)
                        } else {
                            Text("取消自动续费")
                                .font(.caption.weight(.semibold))
                        }
                    }
                    .disabled(isBusy)
                }
            } else if !sub.autoRenewEnabled {
                Text("已关闭自动续费（已成功续费 \(sub.renewalCount) 次）")
                    .font(.caption2)
                    .foregroundStyle(FitTheme.textMuted)
            }
        }
        .padding(14)
        .fitCard()
    }
}

private struct OrderCard: View {
    let order: OrderView
    let isBusy: Bool
    let onSync: () -> Void
    let onCancel: () -> Void

    private var statusColor: Color {
        switch order.orderStatus {
        case .paid: return FitTheme.success
        case .pendingPay: return FitTheme.warning
        case .closed: return FitTheme.textMuted
        case .refunded, .partialRefunded: return FitTheme.vipGold
        case .failed: return FitTheme.danger
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(order.planName)
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(FitTheme.textPrimary)
                Spacer()
                FitStatusPill(title: order.orderStatus.chineseLabel, foreground: statusColor)
            }

            HStack {
                Text("\(order.billingMode.chineseLabel) · \(order.channel.rawValue)")
                    .font(.caption)
                    .foregroundStyle(FitTheme.textSecondary)
                Spacer()
                Text(MoneyFormatter.format(cents: order.amountCents, currency: order.currency))
                    .font(.subheadline.bold().monospacedDigit())
                    .foregroundStyle(FitTheme.textPrimary)
            }

            Text("订单号：\(order.orderNo)")
                .font(.caption2.monospaced())
                .foregroundStyle(FitTheme.textMuted)

            HStack {
                Text("下单时间：\(formatTimestamp(order.createdAt))")
                    .font(.caption2)
                    .foregroundStyle(FitTheme.textMuted)
                Spacer()
                if order.orderStatus == .pendingPay {
                    HStack(spacing: 10) {
                        Button("同步状态", action: onSync)
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(FitTheme.accentVolt)
                        Button("取消订单", role: .destructive, action: onCancel)
                            .font(.caption.weight(.semibold))
                    }
                    .disabled(isBusy)
                }
            }
        }
        .padding(14)
        .fitCard()
    }
}

private func formatTimestamp(_ raw: String) -> String {
    String(raw.replacingOccurrences(of: "T", with: " ").prefix(16))
}
#endif
