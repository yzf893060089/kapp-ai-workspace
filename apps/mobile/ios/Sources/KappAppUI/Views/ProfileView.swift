#if canImport(SwiftUI)
import KappCore
import SwiftUI

public struct ProfileView: View {
    @ObservedObject var session: FitnessSessionStore
    @State private var draftUserId: String = ""
    @State private var draftNickname: String = ""

    public init(session: FitnessSessionStore) {
        self.session = session
    }

    public var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    profileCard
                    vipShortcutCard
                    staticAchievementsCard
                    developerIntegrationSection
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 14)
            }
            .background(FitTheme.background.ignoresSafeArea())
            .navigationTitle("我的")
            .fitInlineNavigationTitle()
            .onAppear {
                draftUserId = session.userId
                draftNickname = session.userNickname
            }
        }
    }

    private var profileCard: some View {
        HStack(spacing: 14) {
            ZStack {
                Circle()
                    .fill(session.isVip ? FitTheme.vipGradient : FitTheme.voltGradient)
                    .frame(width: 58, height: 58)
                Image(systemName: session.isVip ? "crown.fill" : "figure.run")
                    .font(.title2)
                    .foregroundStyle(Color.black)
            }

            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 8) {
                    Text(session.userNickname)
                        .font(.title3.bold())
                        .foregroundStyle(FitTheme.textPrimary)
                    FitStatusPill(
                        title: session.isVip ? "VIP 会员" : "普通用户",
                        foreground: session.isVip ? Color.black : FitTheme.textSecondary,
                        background: session.isVip ? FitTheme.vipGold : FitTheme.surfaceElevated
                    )
                }

                Text("用户 ID：\(session.userId)")
                    .font(.caption.monospaced())
                    .foregroundStyle(FitTheme.textMuted)
            }

            Spacer()

            Button {
                Task { await session.refreshMembership() }
            } label: {
                if session.isLoadingMembership {
                    ProgressView().controlSize(.small)
                } else {
                    Image(systemName: "arrow.clockwise")
                        .foregroundStyle(FitTheme.accentVolt)
                }
            }
            .buttonStyle(.plain)
        }
        .padding(16)
        .fitCard()
    }

    private var vipShortcutCard: some View {
        VStack(spacing: 0) {
            Button {
                session.selectedTab = .membership
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "crown.fill")
                        .foregroundStyle(FitTheme.vipGold)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(session.isVip ? "管理会员卡与权益" : "开通 KappFit VIP 会员卡")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(FitTheme.textPrimary)
                        if session.isVip, let membership = session.membership {
                            Text("剩余 \(membership.remainingDays) 天 · 累计获赠 \(membership.totalDaysGranted) 天")
                                .font(.caption)
                                .foregroundStyle(FitTheme.textSecondary)
                        } else {
                            Text("查看包月/包季/包年及连续包期首期特惠")
                                .font(.caption)
                                .foregroundStyle(FitTheme.textSecondary)
                        }
                    }
                    Spacer()
                    Image(systemName: "chevron.right")
                        .font(.caption)
                        .foregroundStyle(FitTheme.textMuted)
                }
                .padding(14)
            }
            .buttonStyle(.plain)

            Divider().overlay(FitTheme.border)

            NavigationLink {
                OrderHistoryView(session: session)
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "doc.text.fill")
                        .foregroundStyle(FitTheme.accentVolt)
                    Text("我的订单与自动续费订阅")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(FitTheme.textPrimary)
                    Spacer()
                    Image(systemName: "chevron.right")
                        .font(.caption)
                        .foregroundStyle(FitTheme.textMuted)
                }
                .padding(14)
            }
            .buttonStyle(.plain)
        }
        .fitCard()
    }

    private var staticAchievementsCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("运动档案（静态展示）")
                    .font(.headline)
                    .foregroundStyle(FitTheme.textPrimary)
                Spacer()
                Text("2026 Q4")
                    .font(.caption2)
                    .foregroundStyle(FitTheme.textMuted)
            }

            HStack(spacing: 10) {
                ProfileStatTile(value: "48 次", label: "累计完成训练")
                ProfileStatTile(value: "16,420", label: "总燃脂 (kcal)")
                ProfileStatTile(value: "14 天", label: "最长连续打卡")
            }
        }
        .padding(16)
        .fitCard()
    }

    private var developerIntegrationSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("联调与 StoreKit 2 沙盒设置")
                .font(.headline)
                .foregroundStyle(FitTheme.textPrimary)

            VStack(alignment: .leading, spacing: 8) {
                Text("快速切换测试账号（实时请求后端 /membership）")
                    .font(.caption)
                    .foregroundStyle(FitTheme.textSecondary)

                ForEach(DemoAccountPreset.presets) { preset in
                    let isCurrent = session.userId == preset.userId
                    Button {
                        draftUserId = preset.userId
                        draftNickname = preset.nickname
                        Task {
                            await session.switchUser(userId: preset.userId, nickname: preset.nickname)
                        }
                    } label: {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("\(preset.nickname) (\(preset.userId))")
                                    .font(.caption.weight(.bold))
                                    .foregroundStyle(isCurrent ? FitTheme.accentVolt : FitTheme.textPrimary)
                                Text(preset.tagline)
                                    .font(.caption2)
                                    .foregroundStyle(FitTheme.textMuted)
                            }
                            Spacer()
                            if isCurrent {
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundStyle(FitTheme.accentVolt)
                            }
                        }
                        .padding(10)
                        .background(
                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                .fill(FitTheme.surfaceElevated)
                        )
                    }
                    .buttonStyle(.plain)
                }
            }

            VStack(alignment: .leading, spacing: 6) {
                Text("自定义 User ID")
                    .font(.caption)
                    .foregroundStyle(FitTheme.textSecondary)
                HStack(spacing: 8) {
                    TextField("输入 X-User-Id", text: $draftUserId)
                        .font(.caption.monospaced())
                        .padding(10)
                        .background(
                            RoundedRectangle(cornerRadius: 10, style: .continuous)
                                .fill(FitTheme.surfaceElevated)
                        )
                        .autocorrectionDisabled()
                    Button("切换") {
                        Task {
                            await session.switchUser(
                                userId: draftUserId,
                                nickname: draftNickname.isEmpty ? draftUserId : draftNickname
                            )
                        }
                    }
                    .font(.caption.weight(.bold))
                    .foregroundStyle(Color.black)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 10, style: .continuous)
                            .fill(FitTheme.accentVolt)
                    )
                }
            }

            VStack(alignment: .leading, spacing: 6) {
                Text("后端服务地址（真机请改为主机局域网 IP）")
                    .font(.caption)
                    .foregroundStyle(FitTheme.textSecondary)
                HStack(spacing: 8) {
                    TextField("http://127.0.0.1:8080", text: $session.baseURLString)
                        .font(.caption.monospaced())
                        .padding(10)
                        .background(
                            RoundedRectangle(cornerRadius: 10, style: .continuous)
                                .fill(FitTheme.surfaceElevated)
                        )
                        .autocorrectionDisabled()
                    Button("应用") {
                        Task { await session.applyBaseURLAndRefresh() }
                    }
                    .font(.caption.weight(.bold))
                    .foregroundStyle(Color.black)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 10, style: .continuous)
                            .fill(FitTheme.vipGold)
                    )
                }
            }

            Toggle(isOn: $session.allowSandboxFallback) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("StoreKit 未加载商品时启用本地沙盒回退")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(FitTheme.textPrimary)
                    Text("默认已绑定 App/KappMobile.storekit；若直接运行 SwiftPM 可开启回退直连后端验签。")
                        .font(.caption2)
                        .foregroundStyle(FitTheme.textMuted)
                }
            }
            .tint(FitTheme.accentVolt)

            if let syncErr = session.lastSyncError {
                Text("最近同步状态：\(syncErr)")
                    .font(.caption2)
                    .foregroundStyle(FitTheme.danger)
            }
        }
        .padding(16)
        .fitCard()
    }
}

private struct ProfileStatTile: View {
    let value: String
    let label: String

    var body: some View {
        VStack(spacing: 4) {
            Text(value)
                .font(.subheadline.bold().monospacedDigit())
                .foregroundStyle(FitTheme.accentVolt)
            Text(label)
                .font(.caption2)
                .foregroundStyle(FitTheme.textSecondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 12)
        .background(
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(FitTheme.surfaceElevated)
        )
    }
}
#endif
