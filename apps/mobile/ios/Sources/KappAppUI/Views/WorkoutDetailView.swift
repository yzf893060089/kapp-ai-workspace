#if canImport(SwiftUI)
import SwiftUI

public struct WorkoutDetailView: View {
    public let course: WorkoutCourse
    @ObservedObject public var session: FitnessSessionStore
    @State private var showWorkoutTimer = false

    public init(course: WorkoutCourse, session: FitnessSessionStore) {
        self.course = course
        self.session = session
    }

    private var isUnlocked: Bool {
        !course.isVipOnly || session.isVip
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                heroBanner
                metricsStrip
                exercisesSection
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
        }
        .background(FitTheme.background.ignoresSafeArea())
        .safeAreaInset(edge: .bottom) {
            bottomActionBar
        }
        .navigationTitle("课程详情")
        .fitInlineNavigationTitle()
        .sheet(isPresented: $showWorkoutTimer) {
            WorkoutTimerSheet(course: course)
        }
    }

    private var heroBanner: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                CourseAccessBadge(isVipOnly: course.isVipOnly, isUnlocked: isUnlocked)
                FitStatusPill(title: course.category.rawValue, foreground: .white, background: Color.black.opacity(0.32))
                Spacer()
                Image(systemName: course.symbolName)
                    .font(.title)
                    .foregroundStyle(.white.opacity(0.9))
            }

            Text(course.title)
                .font(.title2.bold())
                .foregroundStyle(.white)

            Text(course.subtitle)
                .font(.subheadline)
                .foregroundStyle(Color.white.opacity(0.88))

            Text("教练：\(course.coachName)")
                .font(.caption.weight(.medium))
                .foregroundStyle(FitTheme.accentVolt)
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: course.accentHexColors,
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
        )
    }

    private var metricsStrip: some View {
        HStack(spacing: 10) {
            DetailStatBox(label: "训练时长", value: "\(course.durationMinutes) 分钟", symbol: "clock.fill")
            DetailStatBox(label: "预估燃脂", value: "\(course.calories) kcal", symbol: "flame.fill")
            DetailStatBox(label: "难度等级", value: course.difficulty, symbol: "chart.bar.fill")
        }
    }

    private var exercisesSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("动作编排（\(course.exercises.count) 组）")
                    .font(.headline)
                    .foregroundStyle(FitTheme.textPrimary)
                Spacer()
                if !isUnlocked {
                    Label("VIP 锁定预览", systemImage: "lock.fill")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(FitTheme.vipGold)
                }
            }

            ForEach(Array(course.exercises.enumerated()), id: \.element.id) { index, item in
                HStack(alignment: .top, spacing: 12) {
                    Text("\(index + 1)")
                        .font(.caption.bold().monospacedDigit())
                        .foregroundStyle(Color.black)
                        .frame(width: 24, height: 24)
                        .background(Circle().fill(isUnlocked ? FitTheme.accentVolt : FitTheme.vipGold))

                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text(item.name)
                                .font(.subheadline.weight(.bold))
                                .foregroundStyle(FitTheme.textPrimary)
                            Spacer()
                            Text(item.setsOrDuration)
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(FitTheme.accentVolt)
                        }

                        Text("目标肌群：\(item.targetMuscle)")
                            .font(.caption2)
                            .foregroundStyle(FitTheme.textSecondary)

                        Text(item.tips)
                            .font(.caption)
                            .foregroundStyle(FitTheme.textMuted)
                    }
                }
                .padding(14)
                .fitCard()
            }
        }
    }

    private var bottomActionBar: some View {
        VStack(spacing: 0) {
            Divider().overlay(FitTheme.border)
            if isUnlocked {
                Button {
                    showWorkoutTimer = true
                } label: {
                    Label("开始训练（模拟计时器）", systemImage: "play.fill")
                        .font(.headline)
                        .foregroundStyle(Color.black)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 15)
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(FitTheme.voltGradient)
                        )
                }
                .buttonStyle(.plain)
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            } else {
                Button {
                    session.showPaywallSheet = true
                } label: {
                    Label("开通 VIP 解锁此专业课程", systemImage: "crown.fill")
                        .font(.headline)
                        .foregroundStyle(Color.black)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 15)
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(FitTheme.vipGradient)
                        )
                }
                .buttonStyle(.plain)
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            }
        }
        .background(FitTheme.background.opacity(0.96))
    }
}

private struct DetailStatBox: View {
    let label: String
    let value: String
    let symbol: String

    var body: some View {
        VStack(spacing: 6) {
            Image(systemName: symbol)
                .font(.caption)
                .foregroundStyle(FitTheme.accentVolt)
            Text(value)
                .font(.subheadline.bold())
                .foregroundStyle(FitTheme.textPrimary)
            Text(label)
                .font(.caption2)
                .foregroundStyle(FitTheme.textMuted)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 12)
        .fitCard()
    }
}

private struct WorkoutTimerSheet: View {
    let course: WorkoutCourse
    @Environment(\.dismiss) private var dismiss

    @State private var currentIndex: Int = 0
    @State private var remainingSeconds: Int
    @State private var isRunning: Bool = true
    @State private var isCompleted: Bool = false

    init(course: WorkoutCourse) {
        self.course = course
        let firstDuration = course.exercises.first?.durationSeconds ?? 45
        _remainingSeconds = State(initialValue: firstDuration)
    }

    private var currentExercise: ExerciseItem {
        course.exercises[min(currentIndex, max(course.exercises.count - 1, 0))]
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 24) {
                if isCompleted {
                    completedView
                } else {
                    activeTimerView
                }
            }
            .padding(24)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(FitTheme.background.ignoresSafeArea())
            .navigationTitle(course.title)
            .fitInlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("结束") {
                        dismiss()
                    }
                    .foregroundStyle(FitTheme.textSecondary)
                }
            }
            .task {
                while !Task.isCancelled {
                    try? await Task.sleep(nanoseconds: 1_000_000_000)
                    guard isRunning, !isCompleted else { continue }
                    if remainingSeconds > 1 {
                        remainingSeconds -= 1
                    } else {
                        advanceToNextExercise()
                    }
                }
            }
        }
        .preferredColorScheme(.dark)
    }

    private var activeTimerView: some View {
        VStack(spacing: 22) {
            Text("动作 \(currentIndex + 1) / \(course.exercises.count)")
                .font(.caption.weight(.bold))
                .foregroundStyle(FitTheme.accentVolt)
                .padding(.horizontal, 12)
                .padding(.vertical, 5)
                .background(Capsule().fill(FitTheme.surfaceElevated))

            Spacer()

            ZStack {
                Circle()
                    .stroke(FitTheme.border, lineWidth: 10)
                    .frame(width: 180, height: 180)
                Circle()
                    .trim(from: 0, to: CGFloat(remainingSeconds) / CGFloat(max(currentExercise.durationSeconds, 1)))
                    .stroke(FitTheme.accentVolt, style: StrokeStyle(lineWidth: 10, lineCap: .round))
                    .frame(width: 180, height: 180)
                    .rotationEffect(.degrees(-90))
                    .animation(.linear(duration: 0.3), value: remainingSeconds)

                VStack(spacing: 4) {
                    Text(String(format: "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60))
                        .font(.system(size: 40, weight: .heavy, design: .rounded).monospacedDigit())
                        .foregroundStyle(FitTheme.textPrimary)
                    Text(currentExercise.setsOrDuration)
                        .font(.caption)
                        .foregroundStyle(FitTheme.textSecondary)
                }
            }

            VStack(spacing: 8) {
                Text(currentExercise.name)
                    .font(.title2.bold())
                    .foregroundStyle(FitTheme.textPrimary)
                Text(currentExercise.tips)
                    .font(.subheadline)
                    .foregroundStyle(FitTheme.textSecondary)
                    .multilineTextAlignment(.center)
            }

            Spacer()

            HStack(spacing: 14) {
                Button {
                    isRunning.toggle()
                } label: {
                    Label(isRunning ? "暂停" : "继续", systemImage: isRunning ? "pause.fill" : "play.fill")
                        .font(.headline)
                        .foregroundStyle(FitTheme.textPrimary)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .fitCard()
                }
                .buttonStyle(.plain)

                Button {
                    advanceToNextExercise()
                } label: {
                    Label(currentIndex + 1 < course.exercises.count ? "下一动作" : "完成训练", systemImage: "forward.fill")
                        .font(.headline)
                        .foregroundStyle(Color.black)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(FitTheme.accentVolt)
                        )
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var completedView: some View {
        VStack(spacing: 18) {
            Spacer()
            Image(systemName: "checkmark.seal.fill")
                .font(.system(size: 64))
                .foregroundStyle(FitTheme.accentVolt)
            Text("训练完成！")
                .font(.title.bold())
                .foregroundStyle(FitTheme.textPrimary)
            Text("本次已完成 \(course.title)，预计消耗 \(course.calories) kcal。")
                .font(.subheadline)
                .foregroundStyle(FitTheme.textSecondary)
                .multilineTextAlignment(.center)
            Spacer()
            Button {
                dismiss()
            } label: {
                Text("返回课程页")
                    .font(.headline)
                    .foregroundStyle(Color.black)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 15)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(FitTheme.accentVolt)
                    )
            }
            .buttonStyle(.plain)
        }
    }

    private func advanceToNextExercise() {
        if currentIndex + 1 < course.exercises.count {
            currentIndex += 1
            remainingSeconds = currentExercise.durationSeconds
        } else {
            isRunning = false
            isCompleted = true
        }
    }
}
#endif
