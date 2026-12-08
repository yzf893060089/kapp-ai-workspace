#if canImport(SwiftUI)
import KappCore
import SwiftUI

public struct HomeWorkoutView: View {
    @ObservedObject var session: FitnessSessionStore
    private let stats = WeeklyFitnessStats.sample

    public init(session: FitnessSessionStore) {
        self.session = session
    }

    public var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    headerSection
                    activityRingsCard
                    vipBannerCard
                    featuredSection
                    quickCoursesSection
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 14)
            }
            .background(FitTheme.background.ignoresSafeArea())
            .navigationTitle("今日训练")
            .fitInlineNavigationTitle()
            .refreshable {
                await session.refreshMembership()
            }
        }
    }

    private var headerSection: some View {
        HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text("Hi，\(session.userNickname)")
                    .font(.title2.bold())
                    .foregroundStyle(FitTheme.textPrimary)
                Text("坚持第 \(stats.streakDays) 天 · 保持节奏，今天也全力以赴")
                    .font(.subheadline)
                    .foregroundStyle(FitTheme.textSecondary)
            }
            Spacer()
            Button {
                session.selectedTab = .membership
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "crown.fill")
                        .font(.caption)
                    if session.isVip, let days = session.membership?.remainingDays {
                        Text("VIP · \(days)天")
                            .font(.caption.weight(.bold))
                    } else {
                        Text("开通 VIP")
                            .font(.caption.weight(.bold))
                    }
                }
                .foregroundStyle(session.isVip ? Color.black : FitTheme.vipGold)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(
                    Capsule()
                        .fill(session.isVip ? FitTheme.vipGold : FitTheme.surfaceElevated)
                )
                .overlay(
                    Capsule()
                        .stroke(FitTheme.vipGold.opacity(0.6), lineWidth: session.isVip ? 0 : 1)
                )
            }
            .buttonStyle(.plain)
        }
    }

    private var activityRingsCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Text("今日与本周训练看板")
                    .font(.headline)
                    .foregroundStyle(FitTheme.textPrimary)
                Spacer()
                Text("静态训练数据")
                    .font(.caption2)
                    .foregroundStyle(FitTheme.textMuted)
            }

            HStack(spacing: 12) {
                MetricGaugeTile(
                    title: "今日燃脂",
                    valueText: "\(stats.todayCalories)",
                    unitText: "/ \(stats.calorieGoal) kcal",
                    progress: stats.calorieProgress,
                    tint: FitTheme.accentVolt,
                    symbol: "flame.fill"
                )
                MetricGaugeTile(
                    title: "本周时长",
                    valueText: "\(stats.weeklyMinutes)",
                    unitText: "/ \(stats.weeklyGoalMinutes) 分钟",
                    progress: stats.weeklyMinuteProgress,
                    tint: FitTheme.vipGold,
                    symbol: "clock.fill"
                )
                MetricGaugeTile(
                    title: "本周完成",
                    valueText: "\(stats.completedWorkoutsThisWeek)",
                    unitText: "节 · 连续 \(stats.streakDays) 天",
                    progress: min(Double(stats.completedWorkoutsThisWeek) / 6.0, 1.0),
                    tint: FitTheme.success,
                    symbol: "checkmark.seal.fill"
                )
            }
        }
        .padding(16)
        .fitCard()
    }

    private var vipBannerCard: some View {
        Button {
            session.selectedTab = .membership
        } label: {
            HStack(spacing: 14) {
                Image(systemName: session.isVip ? "crown.fill" : "sparkles")
                    .font(.title2)
                    .foregroundStyle(Color.black)
                    .frame(width: 44, height: 44)
                    .background(Circle().fill(FitTheme.vipGradient))

                VStack(alignment: .leading, spacing: 3) {
                    if session.isVip, let membership = session.membership {
                        Text("KappFit VIP 尊享会员生效中")
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(FitTheme.vipGold)
                        Text("全部 8 节专业训练课程已解锁 · 剩余 \(membership.remainingDays) 天")
                            .font(.caption)
                            .foregroundStyle(FitTheme.textSecondary)
                    } else {
                        Text("升级 KappFit VIP · 连续包月首月仅 ¥15.00")
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(FitTheme.vipGold)
                        Text("解锁全部 HIIT 后燃、力量雕刻与体态修复课程（支持 StoreKit 2 购买）")
                            .font(.caption)
                            .foregroundStyle(FitTheme.textSecondary)
                            .lineLimit(2)
                    }
                }
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.caption.weight(.bold))
                    .foregroundStyle(FitTheme.vipGold)
            }
            .padding(14)
            .fitCard(highlighted: true, highlightColor: FitTheme.vipGold)
        }
        .buttonStyle(.plain)
    }

    private var featuredSection: some View {
        let featured = StaticFitnessCatalog.featuredCourse
        return VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("今日主推训练")
                    .font(.headline)
                    .foregroundStyle(FitTheme.textPrimary)
                Spacer()
                Button("全部课程") {
                    session.selectedTab = .courses
                }
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(FitTheme.accentVolt)
            }

            NavigationLink {
                WorkoutDetailView(course: featured, session: session)
            } label: {
                FeaturedCourseCard(course: featured, isVipUser: session.isVip)
            }
            .buttonStyle(.plain)
        }
    }

    private var quickCoursesSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("精选课程推荐")
                .font(.headline)
                .foregroundStyle(FitTheme.textPrimary)

            ForEach(StaticFitnessCatalog.courses.prefix(4)) { course in
                NavigationLink {
                    WorkoutDetailView(course: course, session: session)
                } label: {
                    CourseRowCard(course: course, isVipUser: session.isVip)
                }
                .buttonStyle(.plain)
            }
        }
    }
}

private struct MetricGaugeTile: View {
    let title: String
    let valueText: String
    let unitText: String
    let progress: Double
    let tint: Color
    let symbol: String

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 4) {
                Image(systemName: symbol)
                    .font(.caption2)
                    .foregroundStyle(tint)
                Text(title)
                    .font(.caption2.weight(.medium))
                    .foregroundStyle(FitTheme.textSecondary)
            }

            Text(valueText)
                .font(.title3.bold().monospacedDigit())
                .foregroundStyle(FitTheme.textPrimary)

            Text(unitText)
                .font(.caption2)
                .foregroundStyle(FitTheme.textMuted)
                .lineLimit(1)

            GeometryReader { proxy in
                ZStack(alignment: .leading) {
                    Capsule()
                        .fill(Color.white.opacity(0.08))
                    Capsule()
                        .fill(tint)
                        .frame(width: max(proxy.size.width * progress, 6))
                }
            }
            .frame(height: 5)
        }
        .padding(11)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(FitTheme.surfaceElevated)
        )
    }
}

private struct FeaturedCourseCard: View {
    let course: WorkoutCourse
    let isVipUser: Bool

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            LinearGradient(
                colors: course.accentHexColors,
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            .frame(height: 168)
            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
            .overlay(alignment: .topTrailing) {
                Image(systemName: course.symbolName)
                    .font(.system(size: 64))
                    .foregroundStyle(Color.white.opacity(0.14))
                    .padding(18)
            }

            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 8) {
                    CourseAccessBadge(isVipOnly: course.isVipOnly, isUnlocked: !course.isVipOnly || isVipUser)
                    FitStatusPill(title: course.difficulty, foreground: .white, background: Color.black.opacity(0.35))
                }

                Text(course.title)
                    .font(.title3.bold())
                    .foregroundStyle(.white)

                Text(course.subtitle)
                    .font(.caption)
                    .foregroundStyle(Color.white.opacity(0.85))
                    .lineLimit(2)

                HStack(spacing: 14) {
                    Label("\(course.durationMinutes) 分钟", systemImage: "clock")
                    Label("\(course.calories) kcal", systemImage: "flame")
                    Label("\(course.exercises.count) 个动作", systemImage: "list.bullet")
                }
                .font(.caption2.weight(.semibold))
                .foregroundStyle(FitTheme.accentVolt)
            }
            .padding(16)
        }
        .overlay(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .stroke(FitTheme.border, lineWidth: 1)
        )
    }
}

/// Shared course row used by both HomeWorkoutView and CourseLibraryView.
public struct CourseRowCard: View {
    public let course: WorkoutCourse
    public let isVipUser: Bool

    public init(course: WorkoutCourse, isVipUser: Bool) {
        self.course = course
        self.isVipUser = isVipUser
    }

    public var body: some View {
        HStack(spacing: 14) {
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: course.accentHexColors,
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .frame(width: 68, height: 68)
                .overlay {
                    Image(systemName: course.symbolName)
                        .font(.title2)
                        .foregroundStyle(.white)
                }

            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 6) {
                    Text(course.title)
                        .font(.subheadline.weight(.bold))
                        .foregroundStyle(FitTheme.textPrimary)
                        .lineLimit(1)
                    Spacer(minLength: 4)
                    CourseAccessBadge(isVipOnly: course.isVipOnly, isUnlocked: !course.isVipOnly || isVipUser)
                }

                Text(course.subtitle)
                    .font(.caption)
                    .foregroundStyle(FitTheme.textSecondary)
                    .lineLimit(1)

                HStack(spacing: 12) {
                    Label("\(course.durationMinutes) 分钟", systemImage: "clock")
                    Label("\(course.calories) kcal", systemImage: "flame")
                    Text(course.category.rawValue)
                }
                .font(.caption2)
                .foregroundStyle(FitTheme.textMuted)
            }
        }
        .padding(12)
        .fitCard()
    }
}

public struct CourseAccessBadge: View {
    public let isVipOnly: Bool
    public let isUnlocked: Bool

    public init(isVipOnly: Bool, isUnlocked: Bool) {
        self.isVipOnly = isVipOnly
        self.isUnlocked = isUnlocked
    }

    public var body: some View {
        if !isVipOnly {
            FitStatusPill(title: "免费", foreground: FitTheme.success)
        } else if isUnlocked {
            FitStatusPill(title: "VIP 已解锁", foreground: FitTheme.accentVolt)
        } else {
            FitStatusPill(title: "VIP 专属", foreground: FitTheme.vipGold)
        }
    }
}
#endif
