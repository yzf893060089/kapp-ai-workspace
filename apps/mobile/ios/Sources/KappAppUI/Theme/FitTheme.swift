#if canImport(SwiftUI)
import SwiftUI

/// Athletic Dark Luxury design tokens for KappFit.
public enum FitTheme {
    public static let background = Color(red: 0.043, green: 0.059, blue: 0.090)       // #0B0F17
    public static let surface = Color(red: 0.078, green: 0.102, blue: 0.149)          // #141A26
    public static let surfaceElevated = Color(red: 0.110, green: 0.141, blue: 0.204)  // #1C2434
    public static let border = Color.white.opacity(0.08)

    public static let accentVolt = Color(red: 0.784, green: 1.000, blue: 0.180)       // #C8FF2E
    public static let vipGold = Color(red: 0.961, green: 0.769, blue: 0.318)          // #F5C451
    public static let vipGoldDeep = Color(red: 0.831, green: 0.608, blue: 0.165)      // #D49B2A

    public static let textPrimary = Color.white
    public static let textSecondary = Color(red: 0.580, green: 0.639, blue: 0.722)    // #94A3B8
    public static let textMuted = Color(red: 0.392, green: 0.455, blue: 0.545)        // #64748B

    public static let success = Color(red: 0.204, green: 0.827, blue: 0.600)          // #34D399
    public static let warning = Color(red: 0.984, green: 0.749, blue: 0.141)          // #FBBF24
    public static let danger = Color(red: 0.973, green: 0.443, blue: 0.443)           // #F87171

    public static var vipGradient: LinearGradient {
        LinearGradient(
            colors: [vipGold, vipGoldDeep],
            startPoint: .topLeading,
            endPoint: .bottomTrailing
        )
    }

    public static var voltGradient: LinearGradient {
        LinearGradient(
            colors: [accentVolt, Color(red: 0.56, green: 0.92, blue: 0.14)],
            startPoint: .topLeading,
            endPoint: .bottomTrailing
        )
    }
}

public struct FitCardModifier: ViewModifier {
    var highlighted: Bool = false
    var highlightColor: Color = FitTheme.vipGold
    var cornerRadius: CGFloat = 18

    public func body(content: Content) -> some View {
        content
            .background(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(highlighted ? FitTheme.surfaceElevated : FitTheme.surface)
            )
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .stroke(
                        highlighted ? highlightColor.opacity(0.85) : FitTheme.border,
                        lineWidth: highlighted ? 1.5 : 1
                    )
            )
    }
}

public extension View {
    func fitCard(
        highlighted: Bool = false,
        highlightColor: Color = FitTheme.vipGold,
        cornerRadius: CGFloat = 18
    ) -> some View {
        modifier(FitCardModifier(
            highlighted: highlighted,
            highlightColor: highlightColor,
            cornerRadius: cornerRadius
        ))
    }

    /// Guarded iOS-only inline navigation title display mode so SwiftPM builds cleanly on macOS.
    @ViewBuilder
    func fitInlineNavigationTitle() -> some View {
        #if os(iOS)
        self.navigationBarTitleDisplayMode(.inline)
        #else
        self
        #endif
    }
}

public struct FitStatusPill: View {
    public let title: String
    public let foreground: Color
    public let background: Color

    public init(title: String, foreground: Color, background: Color? = nil) {
        self.title = title
        self.foreground = foreground
        self.background = background ?? foreground.opacity(0.16)
    }

    public var body: some View {
        Text(title)
            .font(.caption2.weight(.semibold))
            .foregroundStyle(foreground)
            .padding(.horizontal, 9)
            .padding(.vertical, 4)
            .background(Capsule().fill(background))
    }
}
#endif
