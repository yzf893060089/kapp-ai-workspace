#if canImport(SwiftUI)
import SwiftUI

public struct CourseLibraryView: View {
    @ObservedObject var session: FitnessSessionStore
    @State private var selectedCategory: WorkoutCategory = .all

    public init(session: FitnessSessionStore) {
        self.session = session
    }

    private var filteredCourses: [WorkoutCourse] {
        if selectedCategory == .all {
            return StaticFitnessCatalog.courses
        }
        return StaticFitnessCatalog.courses.filter { $0.category == selectedCategory }
    }

    public var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                categoryFilterBar

                ScrollView {
                    LazyVStack(spacing: 12) {
                        statusHeader

                        ForEach(filteredCourses) { course in
                            NavigationLink {
                                WorkoutDetailView(course: course, session: session)
                            } label: {
                                CourseRowCard(course: course, isVipUser: session.isVip)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 12)
                }
            }
            .background(FitTheme.background.ignoresSafeArea())
            .navigationTitle("健身课程库")
            .fitInlineNavigationTitle()
        }
    }

    private var categoryFilterBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                ForEach(WorkoutCategory.allCases) { category in
                    let isSelected = selectedCategory == category
                    Button {
                        selectedCategory = category
                    } label: {
                        HStack(spacing: 6) {
                            Image(systemName: category.symbolName)
                                .font(.caption)
                            Text(category.rawValue)
                                .font(.subheadline.weight(.semibold))
                        }
                        .foregroundStyle(isSelected ? Color.black : FitTheme.textSecondary)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 8)
                        .background(
                            Capsule()
                                .fill(isSelected ? FitTheme.accentVolt : FitTheme.surface)
                        )
                        .overlay(
                            Capsule()
                                .stroke(isSelected ? Color.clear : FitTheme.border, lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
        }
        .background(FitTheme.background)
    }

    private var statusHeader: some View {
        HStack {
            Text("共 \(filteredCourses.count) 节课程")
                .font(.caption.weight(.medium))
                .foregroundStyle(FitTheme.textMuted)
            Spacer()
            if session.isVip {
                Label("VIP 会员畅练全部课程", systemImage: "checkmark.circle.fill")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(FitTheme.accentVolt)
            } else {
                Button {
                    session.showPaywallSheet = true
                } label: {
                    Label("解锁 5 节 VIP 专属课", systemImage: "crown.fill")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(FitTheme.vipGold)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.bottom, 2)
    }
}
#endif
