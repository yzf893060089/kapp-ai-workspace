#if canImport(SwiftUI)
import KappCore
import SwiftUI

/// Root entry view mounted by `App/KappMobileApp.swift`.
public struct KappRootView: View {
    @StateObject private var session: FitnessSessionStore

    public init(config: ApiConfig = .localDefault) {
        _session = StateObject(wrappedValue: FitnessSessionStore(config: config))
    }

    public var body: some View {
        TabView(selection: $session.selectedTab) {
            HomeWorkoutView(session: session)
                .tabItem {
                    Label("训练", systemImage: "flame.fill")
                }
                .tag(FitTab.home)

            CourseLibraryView(session: session)
                .tabItem {
                    Label("课程", systemImage: "figure.strengthtraining.traditional")
                }
                .tag(FitTab.courses)

            NavigationStack {
                MembershipPaywallView(session: session, isPresentedAsSheet: false)
            }
            .tabItem {
                Label("会员", systemImage: "crown.fill")
            }
            .tag(FitTab.membership)

            ProfileView(session: session)
                .tabItem {
                    Label("我的", systemImage: "person.crop.circle.fill")
                }
                .tag(FitTab.profile)
        }
        .tint(FitTheme.accentVolt)
        .preferredColorScheme(.dark)
        .sheet(isPresented: $session.showPaywallSheet) {
            NavigationStack {
                MembershipPaywallView(session: session, isPresentedAsSheet: true)
            }
            .preferredColorScheme(.dark)
        }
        .task {
            await session.refreshMembership()
        }
    }
}
#endif
