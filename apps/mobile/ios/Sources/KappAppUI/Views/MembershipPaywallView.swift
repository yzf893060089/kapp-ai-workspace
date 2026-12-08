#if canImport(SwiftUI)
import KappCore
import SwiftUI

public struct MembershipPaywallView: View {
    @ObservedObject var session: FitnessSessionStore
    @StateObject private var vm = PaywallViewModel()
    public let isPresentedAsSheet: Bool
    @Environment(\.dismiss) private var dismiss

    public init(session: FitnessSessionStore, isPresentedAsSheet: Bool = false) {
        self.session = session
        self.isPresentedAsSheet = isPresentedAsSheet
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                vipHeroHeader
                feedbackBanners
                billingModeSelector
                plansSection
                benefitsCard
                purchaseCTASection
                secondaryActionsRow
                complianceFooter
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
        }
        .background(FitTheme.background.ignoresSafeArea())
        .navigationTitle("KappFit 会员中心")
        .fitInlineNavigationTitle()
        .toolbar {
            if isPresentedAsSheet {
                ToolbarItem(placement: .cancellationAction) {
                    Button("关闭") {
                        dismiss()
                    }
                    .foregroundStyle(FitTheme.textSecondary)
                }
            }
        }
        .task(id: session.userId) {
            await vm.loadCatalog(session: session)
        }
        .refreshable {
            await vm.loadCatalog(session: session)
        }
    }

    private var vipHeroHeader: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                HStack(spacing: 6) {
                    Image(systemName: "crown.fill")
                        .foregroundStyle(FitTheme.vipGold)
                    Text(session.isVip ? "KappFit VIP 会员已激活" : "升级 KappFit PRO 会员")
                        .font(.headline)
                        .foregroundStyle(FitTheme.vipGold)
                }
                Spacer()
                FitStatusPill(
                    title: "Apple IAP 专线",
                    foreground: FitTheme.textSecondary,
                    background: FitTheme.surfaceElevated
                )
            }

            if session.isVip, let membership = session.membership {
                Text("当前账号（\(membership.userId)）VIP 剩余 \(membership.remainingDays) 天")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(FitTheme.textPrimary)
                if let endAt = membership.effectiveEndAt {
                    Text("有效期至：\(endAt.replacingOccurrences(of: "T", with: " "))")
                        .font(.caption)
                        .foregroundStyle(FitTheme.textSecondary)
                }
            } else {
                Text("解锁全部专业训练课程、减脂增肌周期计划与无广告训练体验。")
                    .font(.subheadline)
                    .foregroundStyle(FitTheme.textSecondary)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .fitCard(highlighted: true, highlightColor: FitTheme.vipGold)
    }

    @ViewBuilder
    private var feedbackBanners: some View {
        if let success = vm.successBanner {
            BannerBox(title: success, icon: "checkmark.seal.fill", tint: FitTheme.success)
        }
        if let info = vm.infoMessage {
            BannerBox(title: info, icon: "info.circle.fill", tint: FitTheme.warning)
        }
        if let error = vm.errorMessage {
            VStack(alignment: .leading, spacing: 10) {
                BannerBox(title: error, icon: "exclamationmark.triangle.fill", tint: FitTheme.danger)
                HStack {
                    Text("接口地址：\(session.baseURLString)")
                        .font(.caption2)
                        .foregroundStyle(FitTheme.textMuted)
                    Spacer()
                    Button("重新加载") {
                        Task { await vm.loadCatalog(session: session) }
                    }
                    .font(.caption.weight(.bold))
                    .foregroundStyle(FitTheme.accentVolt)
                }
            }
        }
    }

    private var billingModeSelector: some View {
        Picker(
            "购买方式",
            selection: Binding(
                get: { vm.selectedBillingMode },
                set: { vm.selectBillingMode($0) }
            )
        ) {
            Text("连续包期（首期特惠）").tag(BillingMode.autoRenew)
            Text("单次购买（不续费）").tag(BillingMode.oneTime)
        }
        .pickerStyle(.segmented)
    }

    @ViewBuilder
    private var plansSection: some View {
        if vm.isLoadingPlans && vm.catalog == nil {
            HStack(spacing: 10) {
                ProgressView()
                    .tint(FitTheme.vipGold)
                Text("正在从交易中心同步实时会员价格...")
                    .font(.subheadline)
                    .foregroundStyle(FitTheme.textSecondary)
            }
            .frame(maxWidth: .infinity, alignment: .center)
            .padding(.vertical, 28)
            .fitCard()
        } else if vm.filteredPlans.isEmpty {
            VStack(spacing: 10) {
                Text("暂无可选会员方案")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(FitTheme.textPrimary)
                Text("请启动本地后端服务（apps/server）后下拉刷新获取商品目录")
                    .font(.caption)
                    .foregroundStyle(FitTheme.textSecondary)
                Button("立即重试") {
                    Task { await vm.loadCatalog(session: session) }
                }
                .font(.caption.weight(.bold))
                .foregroundStyle(FitTheme.accentVolt)
            }
            .frame(maxWidth: .infinity)
            .padding(22)
            .fitCard()
        } else {
            VStack(spacing: 12) {
                ForEach(vm.filteredPlans) { plan in
                    let isSelected = vm.selectedPlan?.planCode == plan.planCode
                    Button {
                        vm.selectedPlanCode = plan.planCode
                    } label: {
                        PlanOptionRow(plan: plan, isSelected: isSelected)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private var benefitsCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("VIP 专属训练权益")
                .font(.subheadline.weight(.bold))
                .foregroundStyle(FitTheme.textPrimary)

            BenefitRow(icon: "bolt.heart.fill", text: "解锁全部 HIIT 后燃、哑铃增肌与脊柱修复 VIP 课程")
            BenefitRow(icon: "applelogo", text: "通过 Apple Pay / StoreKit 2 购买并实时到账")
            BenefitRow(icon: "arrow.clockwise.circle.fill", text: "支持随心切换自动续费与恢复历史苹果订阅")
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .fitCard()
    }

    private var purchaseCTASection: some View {
        Button {
            Task { await vm.purchaseSelectedPlan(session: session) }
        } label: {
            HStack(spacing: 10) {
                if vm.isPurchasing {
                    ProgressView()
                        .tint(.black)
                    Text("正在通过 Apple IAP 确认...")
                } else if let plan = vm.selectedPlan {
                    Image(systemName: "applelogo")
                    Text("立即开通 · \(MoneyFormatter.format(cents: plan.displayPriceCents, currency: plan.currency))")
                } else {
                    Text("请选择会员卡")
                }
            }
            .font(.headline)
            .foregroundStyle(Color.black)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 16)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(vm.selectedPlan == nil ? FitTheme.vipGold.opacity(0.35) : FitTheme.vipGold)
            )
        }
        .buttonStyle(.plain)
        .disabled(vm.selectedPlan == nil || vm.isPurchasing || vm.isRestoring)
    }

    private var secondaryActionsRow: some View {
        HStack(spacing: 12) {
            Button {
                Task { await vm.restorePurchases(session: session) }
            } label: {
                HStack(spacing: 6) {
                    if vm.isRestoring {
                        ProgressView()
                            .controlSize(.small)
                    } else {
                        Image(systemName: "arrow.counterclockwise")
                    }
                    Text("恢复购买")
                }
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(FitTheme.textPrimary)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .fitCard()
            }
            .buttonStyle(.plain)
            .disabled(vm.isPurchasing || vm.isRestoring)

            NavigationLink {
                OrderHistoryView(session: session)
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "doc.text.magnifyingglass")
                    Text("订单与订阅")
                }
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(FitTheme.accentVolt)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .fitCard()
            }
            .buttonStyle(.plain)
        }
    }

    private var complianceFooter: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Apple 订阅说明：")
                .font(.caption2.weight(.semibold))
                .foregroundStyle(FitTheme.textSecondary)
            Text("1. 付款由您的 iTunes / Apple ID 账户通过 Apple IAP（StoreKit 2）确认完成。\n2. 连续包期产品将在当前周期结束前 24 小时自动续费，可随时在「订单与订阅」或系统设置中取消。\n3. 开发联调模式下可在「我的 -> 联调与沙盒设置」中开关本地沙盒凭证兜底。")
                .font(.caption2)
                .foregroundStyle(FitTheme.textMuted)
        }
        .padding(.top, 4)
    }
}

private struct PlanOptionRow: View {
    let plan: PlanView
    let isSelected: Bool

    private var appleProductId: String {
        plan.availableChannels.first(where: { $0.channel == .appleIap })?.externalProductId ?? plan.planCode
    }

    var body: some View {
        HStack(alignment: .center, spacing: 12) {
            Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                .font(.title3)
                .foregroundStyle(isSelected ? FitTheme.vipGold : FitTheme.textMuted)

            VStack(alignment: .leading, spacing: 5) {
                HStack(spacing: 8) {
                    Text(plan.planName)
                        .font(.subheadline.weight(.bold))
                        .foregroundStyle(FitTheme.textPrimary)

                    if plan.eligibleForIntroPrice {
                        FitStatusPill(title: "首期特惠", foreground: Color.black, background: FitTheme.vipGold)
                    } else if plan.billingMode == .autoRenew {
                        FitStatusPill(title: "自动续费", foreground: FitTheme.accentVolt)
                    }
                }

                Text(plan.description ?? "畅享全站 VIP 课程 · 有效期 \(plan.durationDays) 天")
                    .font(.caption)
                    .foregroundStyle(FitTheme.textSecondary)

                Text("Apple SKU: \(appleProductId)")
                    .font(.caption2.monospaced())
                    .foregroundStyle(FitTheme.textMuted)
            }

            Spacer(minLength: 8)

            VStack(alignment: .trailing, spacing: 3) {
                Text(MoneyFormatter.format(cents: plan.displayPriceCents, currency: plan.currency))
                    .font(.title3.bold().monospacedDigit())
                    .foregroundStyle(isSelected ? FitTheme.vipGold : FitTheme.textPrimary)

                if plan.listPriceCents > plan.displayPriceCents {
                    Text(MoneyFormatter.format(cents: plan.listPriceCents, currency: plan.currency))
                        .font(.caption2.monospacedDigit())
                        .strikethrough()
                        .foregroundStyle(FitTheme.textMuted)
                }

                if plan.billingMode == .autoRenew, let renewCents = plan.renewPriceCents {
                    Text("续费 \(MoneyFormatter.format(cents: renewCents, currency: plan.currency))/\(plan.periodType.unitLabel)")
                        .font(.caption2)
                        .foregroundStyle(FitTheme.textSecondary)
                }
            }
        }
        .padding(14)
        .fitCard(highlighted: isSelected, highlightColor: FitTheme.vipGold)
    }
}

private struct BenefitRow: View {
    let icon: String
    let text: String

    var body: some View {
        HStack(spacing: 10) {
            Image(systemName: icon)
                .font(.caption)
                .foregroundStyle(FitTheme.vipGold)
                .frame(width: 20)
            Text(text)
                .font(.caption)
                .foregroundStyle(FitTheme.textSecondary)
        }
    }
}

private struct BannerBox: View {
    let title: String
    let icon: String
    let tint: Color

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: icon)
                .foregroundStyle(tint)
            Text(title)
                .font(.caption)
                .foregroundStyle(FitTheme.textPrimary)
            Spacer()
        }
        .padding(12)
        .background(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(tint.opacity(0.14))
        )
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(tint.opacity(0.45), lineWidth: 1)
        )
    }
}
#endif
