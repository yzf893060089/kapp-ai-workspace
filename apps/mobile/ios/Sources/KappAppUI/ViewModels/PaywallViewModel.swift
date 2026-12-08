#if canImport(SwiftUI)
import Foundation
import KappCore

@MainActor
public final class PaywallViewModel: ObservableObject {
    @Published public var catalog: CatalogView?
    @Published public var selectedBillingMode: BillingMode = .autoRenew
    @Published public var selectedPlanCode: String?

    @Published public var isLoadingPlans: Bool = false
    @Published public var isPurchasing: Bool = false
    @Published public var isRestoring: Bool = false

    @Published public var errorMessage: String?
    @Published public var infoMessage: String?
    @Published public var successBanner: String?
    @Published public var lastVerifiedOrder: OrderView?

    public init() {}

    public var filteredPlans: [PlanView] {
        guard let plans = catalog?.plans else { return [] }
        return plans
            .filter { $0.billingMode == selectedBillingMode }
            .sorted { $0.durationDays < $1.durationDays }
    }

    public var selectedPlan: PlanView? {
        if let selectedPlanCode,
           let matched = filteredPlans.first(where: { $0.planCode == selectedPlanCode }) {
            return matched
        }
        return filteredPlans.first
    }

    public func selectBillingMode(_ mode: BillingMode) {
        selectedBillingMode = mode
        if !filteredPlans.contains(where: { $0.planCode == selectedPlanCode }) {
            selectedPlanCode = filteredPlans.first?.planCode
        }
    }

    public func loadCatalog(session: FitnessSessionStore) async {
        isLoadingPlans = true
        errorMessage = nil
        defer { isLoadingPlans = false }

        do {
            async let catalogTask = session.makeTradeClient().listPlans()
            async let membershipTask: Void = session.refreshMembership()
            let loadedCatalog = try await catalogTask
            _ = await membershipTask
            self.catalog = loadedCatalog
            if selectedPlan == nil {
                selectedPlanCode = filteredPlans.first?.planCode
            }
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    public func purchaseSelectedPlan(session: FitnessSessionStore) async {
        guard let plan = selectedPlan else {
            errorMessage = "请先选择一张会员卡"
            return
        }

        isPurchasing = true
        errorMessage = nil
        infoMessage = nil
        successBanner = nil
        defer { isPurchasing = false }

        do {
            let coordinator = session.makePurchaseCoordinator()
            let outcome = try await coordinator.purchasePlan(plan)
            session.membership = outcome.membership
            lastVerifiedOrder = outcome.verifiedOrder
            successBanner = "开通成功！\(plan.planName) 已到账（订单号 \(outcome.verifiedOrder.orderNo)），VIP 剩余 \(outcome.membership.remainingDays) 天。"
            // Reload plans so intro-offer eligibility immediately reflects server rules.
            if let refreshedCatalog = try? await session.makeTradeClient().listPlans() {
                self.catalog = refreshedCatalog
            }
        } catch let iapError as AppleIAPError {
            if iapError == .userCancelled {
                infoMessage = iapError.localizedDescription
            } else {
                errorMessage = iapError.localizedDescription
            }
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    public func restorePurchases(session: FitnessSessionStore) async {
        isRestoring = true
        errorMessage = nil
        infoMessage = nil
        successBanner = nil
        defer { isRestoring = false }

        do {
            let result = try await session.makePurchaseCoordinator().restorePurchases()
            if let restoredMembership = result.membership {
                session.membership = restoredMembership
            } else {
                await session.refreshMembership()
            }
            if result.restored {
                successBanner = result.message ?? "已为您恢复 \(result.restoredSubscriptionCount) 笔有效会员订阅"
            } else {
                infoMessage = result.message ?? "未检测到可恢复的有效苹果会员订阅"
            }
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
#endif
