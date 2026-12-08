#if canImport(SwiftUI)
import Foundation
import SwiftUI

public enum WorkoutCategory: String, CaseIterable, Identifiable, Sendable {
    case all = "全部"
    case hiit = "减脂HIIT"
    case strength = "力量增肌"
    case yoga = "瑜伽拉伸"
    case core = "核心塑形"

    public var id: String { rawValue }

    public var symbolName: String {
        switch self {
        case .all: return "square.grid.2x2.fill"
        case .hiit: return "flame.fill"
        case .strength: return "dumbbell.fill"
        case .yoga: return "figure.mind.and.body"
        case .core: return "figure.core.training"
        }
    }
}

public struct ExerciseItem: Identifiable, Hashable, Sendable {
    public let id: String
    public let name: String
    public let setsOrDuration: String
    public let targetMuscle: String
    public let tips: String
    public let sfSymbol: String
    public let durationSeconds: Int

    public init(
        id: String,
        name: String,
        setsOrDuration: String,
        targetMuscle: String,
        tips: String,
        sfSymbol: String,
        durationSeconds: Int
    ) {
        self.id = id
        self.name = name
        self.setsOrDuration = setsOrDuration
        self.targetMuscle = targetMuscle
        self.tips = tips
        self.sfSymbol = sfSymbol
        self.durationSeconds = durationSeconds
    }
}

public struct WorkoutCourse: Identifiable, Hashable, Sendable {
    public let id: String
    public let title: String
    public let subtitle: String
    public let category: WorkoutCategory
    public let durationMinutes: Int
    public let calories: Int
    public let difficulty: String
    public let coachName: String
    public let isVipOnly: Bool
    public let accentHexColors: [Color]
    public let symbolName: String
    public let exercises: [ExerciseItem]

    public init(
        id: String,
        title: String,
        subtitle: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        calories: Int,
        difficulty: String,
        coachName: String,
        isVipOnly: Bool,
        accentHexColors: [Color],
        symbolName: String,
        exercises: [ExerciseItem]
    ) {
        self.id = id
        self.title = title
        self.subtitle = subtitle
        self.category = category
        self.durationMinutes = durationMinutes
        self.calories = calories
        self.difficulty = difficulty
        self.coachName = coachName
        self.isVipOnly = isVipOnly
        self.accentHexColors = accentHexColors
        self.symbolName = symbolName
        self.exercises = exercises
    }
}

public struct WeeklyFitnessStats: Sendable {
    public let todayCalories: Int
    public let calorieGoal: Int
    public let weeklyMinutes: Int
    public let weeklyGoalMinutes: Int
    public let streakDays: Int
    public let completedWorkoutsThisWeek: Int

    public static let sample = WeeklyFitnessStats(
        todayCalories: 420,
        calorieGoal: 600,
        weeklyMinutes: 185,
        weeklyGoalMinutes: 240,
        streakDays: 9,
        completedWorkoutsThisWeek: 5
    )

    public var calorieProgress: Double {
        min(Double(todayCalories) / Double(max(calorieGoal, 1)), 1.0)
    }

    public var weeklyMinuteProgress: Double {
        min(Double(weeklyMinutes) / Double(max(weeklyGoalMinutes, 1)), 1.0)
    }
}

public enum StaticFitnessCatalog {
    public static let courses: [WorkoutCourse] = [
        WorkoutCourse(
            id: "course-morning-stretch",
            title: "晨间唤醒动态拉伸",
            subtitle: "激活脊柱与髋关节灵活性，12 分钟开启清醒一天",
            category: .yoga,
            durationMinutes: 12,
            calories: 80,
            difficulty: "入门 K1",
            coachName: "林悦 · 认证瑜伽导师",
            isVipOnly: false,
            accentHexColors: [Color(red: 0.14, green: 0.44, blue: 0.56), Color(red: 0.08, green: 0.22, blue: 0.34)],
            symbolName: "figure.mind.and.body",
            exercises: [
                ExerciseItem(id: "ex-101", name: "猫牛式脊柱流动", setsOrDuration: "60 秒", targetMuscle: "胸椎与下背", tips: "吸气抬头延展脊柱，呼气拱背推地", sfSymbol: "wind", durationSeconds: 60),
                ExerciseItem(id: "ex-102", name: "世界最伟大拉伸", setsOrDuration: "左右各 45 秒", targetMuscle: "髋屈肌 · 胸椎", tips: "前脚掌踩实，旋转上身指尖指向天花板", sfSymbol: "figure.cooldown", durationSeconds: 90),
                ExerciseItem(id: "ex-103", name: "下犬式动态踩踏", setsOrDuration: "60 秒", targetMuscle: "小腿 · 腘绳肌", tips: "保持背部平直，交替下压脚跟", sfSymbol: "figure.yoga", durationSeconds: 60)
            ]
        ),
        WorkoutCourse(
            id: "course-zero-tabata",
            title: "零器械燃脂 TABATA 入门",
            subtitle: "20 秒全力输出 + 10 秒间歇，居家高效率刷脂",
            category: .hiit,
            durationMinutes: 18,
            calories: 210,
            difficulty: "进阶 K2",
            coachName: "陈燃 · 体能教练",
            isVipOnly: false,
            accentHexColors: [Color(red: 0.58, green: 0.24, blue: 0.16), Color(red: 0.25, green: 0.10, blue: 0.12)],
            symbolName: "flame.fill",
            exercises: [
                ExerciseItem(id: "ex-201", name: "开合跳热身", setsOrDuration: "45 秒 × 2 组", targetMuscle: "全身心肺", tips: "前脚掌轻盈落地，保持核心微收", sfSymbol: "figure.jumprope", durationSeconds: 45),
                ExerciseItem(id: "ex-202", name: "标准徒手深蹲", setsOrDuration: "40 秒 × 3 组", targetMuscle: "股四头肌 · 臀大肌", tips: "膝盖与脚尖同向，臀部向后坐至大腿平行", sfSymbol: "figure.squat", durationSeconds: 40),
                ExerciseItem(id: "ex-203", name: "高速登山跑", setsOrDuration: "30 秒 × 3 组", targetMuscle: "核心 · 心肺", tips: "双肩稳定在手腕正上方，骨盆不要左右晃动", sfSymbol: "figure.run", durationSeconds: 30)
            ]
        ),
        WorkoutCourse(
            id: "course-core-base",
            title: "居家核心基础稳定训练",
            subtitle: "强化深层腹横肌，改善久坐腰酸与骨盆前倾",
            category: .core,
            durationMinutes: 15,
            calories: 130,
            difficulty: "入门 K1",
            coachName: "周骁 · 康复训练师",
            isVipOnly: false,
            accentHexColors: [Color(red: 0.17, green: 0.45, blue: 0.36), Color(red: 0.08, green: 0.20, blue: 0.18)],
            symbolName: "figure.core.training",
            exercises: [
                ExerciseItem(id: "ex-301", name: "死虫式核心控制", setsOrDuration: "45 秒 × 3 组", targetMuscle: "深层腹横肌", tips: "下腰始终紧贴地面，对侧手脚缓慢下放", sfSymbol: "figure.core.training", durationSeconds: 45),
                ExerciseItem(id: "ex-302", name: "臀桥顶峰收缩", setsOrDuration: "15 次 × 3 组", targetMuscle: "臀大肌 · 竖脊肌", tips: "顶峰停顿 2 秒，感受臀部主动发力而非腰椎代偿", sfSymbol: "figure.strengthtraining.functional", durationSeconds: 50),
                ExerciseItem(id: "ex-303", name: "标准平板支撑", setsOrDuration: "45 秒 × 2 组", targetMuscle: "核心肌群", tips: "收紧腹部与臀部，耳肩髋膝踝成一条直线", sfSymbol: "timer", durationSeconds: 45)
            ]
        ),
        WorkoutCourse(
            id: "course-pro-hiit",
            title: "PRO 极速后燃 HIIT 强化",
            subtitle: "VIP 专享高强度代谢冲击，触发训练后 24 小时持续耗氧",
            category: .hiit,
            durationMinutes: 28,
            calories: 380,
            difficulty: "挑战 K4",
            coachName: "陈燃 · 国家二级运动员",
            isVipOnly: true,
            accentHexColors: [Color(red: 0.62, green: 0.45, blue: 0.12), Color(red: 0.24, green: 0.16, blue: 0.07)],
            symbolName: "bolt.heart.fill",
            exercises: [
                ExerciseItem(id: "ex-401", name: "波比跳接纵跳", setsOrDuration: "40 秒 × 4 组", targetMuscle: "全身爆发与心肺", tips: "撑地时核心紧绷不要塌腰，起跳充分伸髋", sfSymbol: "bolt.fill", durationSeconds: 40),
                ExerciseItem(id: "ex-402", name: "深蹲跳接箭步蹲", setsOrDuration: "45 秒 × 4 组", targetMuscle: "下肢爆发 · 臀腿", tips: "落地屈膝缓冲，保护膝关节", sfSymbol: "figure.highintensity.intervaltraining", durationSeconds: 45),
                ExerciseItem(id: "ex-403", name: "高抬腿冲刺", setsOrDuration: "30 秒 × 4 组", targetMuscle: "髂腰肌 · 极速燃脂", tips: "摆臂配合步频，尽量抬高膝盖至髋部高度", sfSymbol: "flame.fill", durationSeconds: 30),
                ExerciseItem(id: "ex-404", name: "平板开合撑", setsOrDuration: "40 秒 × 3 组", targetMuscle: "核心 · 肩袖稳定", tips: "保持躯干平稳，控制呼吸节奏", sfSymbol: "figure.core.training", durationSeconds: 40)
            ]
        ),
        WorkoutCourse(
            id: "course-upper-dumbbell",
            title: "哑铃上肢泵感雕刻计划",
            subtitle: "胸肩背手臂黄金分化训练，打造立体倒三角上肢轮廓",
            category: .strength,
            durationMinutes: 35,
            calories: 310,
            difficulty: "高阶 K3",
            coachName: "Marco · 力量举教练",
            isVipOnly: true,
            accentHexColors: [Color(red: 0.25, green: 0.29, blue: 0.62), Color(red: 0.11, green: 0.13, blue: 0.28)],
            symbolName: "dumbbell.fill",
            exercises: [
                ExerciseItem(id: "ex-501", name: "哑铃地板卧推", setsOrDuration: "12 次 × 4 组", targetMuscle: "胸大肌 · 三头肌", tips: "手肘微内收呈 45 度，下放上臂轻触地面后发力推起", sfSymbol: "dumbbell.fill", durationSeconds: 60),
                ExerciseItem(id: "ex-502", name: "俯身单臂哑铃划船", setsOrDuration: "每侧 12 次 × 4 组", targetMuscle: "背阔肌 · 菱形肌", tips: "用肘关节带动向髋部拉起，避免借力耸肩", sfSymbol: "figure.strengthtraining.traditional", durationSeconds: 60),
                ExerciseItem(id: "ex-503", name: "站姿哑铃推举", setsOrDuration: "10 次 × 3 组", targetMuscle: "三角肌前中束", tips: "收紧腹肌防止腰椎过度反弓", sfSymbol: "arrow.up.circle.fill", durationSeconds: 50)
            ]
        ),
        WorkoutCourse(
            id: "course-lower-power",
            title: "下肢爆发力与臀腿塑形",
            subtitle: "保加利亚分腿蹲 + 罗马尼亚硬拉，重塑紧致臀线与下肢力量",
            category: .strength,
            durationMinutes: 40,
            calories: 420,
            difficulty: "挑战 K4",
            coachName: "Marco · 力量举教练",
            isVipOnly: true,
            accentHexColors: [Color(red: 0.36, green: 0.22, blue: 0.56), Color(red: 0.14, green: 0.10, blue: 0.24)],
            symbolName: "figure.strengthtraining.traditional",
            exercises: [
                ExerciseItem(id: "ex-601", name: "保加利亚分腿蹲", setsOrDuration: "每侧 10 次 × 4 组", targetMuscle: "臀大肌 · 股四头肌", tips: "重心落在前脚掌与足中，上身微前倾锁定臀部张力", sfSymbol: "figure.squat", durationSeconds: 60),
                ExerciseItem(id: "ex-602", name: "哑铃罗马尼亚硬拉", setsOrDuration: "12 次 × 4 组", targetMuscle: "腘绳肌 · 臀大肌", tips: "屈髋向后推，哑铃紧贴大腿前侧下放至小腿中段", sfSymbol: "dumbbell.fill", durationSeconds: 60),
                ExerciseItem(id: "ex-603", name: "相扑深蹲脉冲", setsOrDuration: "45 秒 × 3 组", targetMuscle: "大腿内侧 · 臀部", tips: "双脚宽距外八站立，底部做小幅度持续对抗", sfSymbol: "figure.strengthtraining.functional", durationSeconds: 45)
            ]
        ),
        WorkoutCourse(
            id: "course-abs-21",
            title: "马甲线 21 天核心进阶",
            subtitle: "上腹、下腹、腹斜肌全维度刺激，雕刻清晰线条",
            category: .core,
            durationMinutes: 22,
            calories: 230,
            difficulty: "高阶 K3",
            coachName: "林悦 · 形体雕塑导师",
            isVipOnly: true,
            accentHexColors: [Color(red: 0.52, green: 0.20, blue: 0.42), Color(red: 0.22, green: 0.09, blue: 0.20)],
            symbolName: "sparkles",
            exercises: [
                ExerciseItem(id: "ex-701", name: "仰卧单车卷腹", setsOrDuration: "45 秒 × 3 组", targetMuscle: "腹内外斜肌", tips: "用肩胛骨旋转带动手肘找对侧膝盖，不抱头拉颈椎", sfSymbol: "figure.core.training", durationSeconds: 45),
                ExerciseItem(id: "ex-702", name: "悬垂/仰卧举腿", setsOrDuration: "15 次 × 3 组", targetMuscle: "下腹部", tips: "下放时脚跟不落地，保持下腹持续紧张", sfSymbol: "arrow.up.and.down", durationSeconds: 45),
                ExerciseItem(id: "ex-703", name: "俄罗斯转体", setsOrDuration: "40 秒 × 3 组", targetMuscle: "腹斜肌 · 核心耐力", tips: "保持胸部打开，视线随双手转动", sfSymbol: "arrow.triangle.2.circlepath", durationSeconds: 40)
            ]
        ),
        WorkoutCourse(
            id: "course-fascia-recovery",
            title: "跑后深度筋膜放松与修复",
            subtitle: "针对高强度训练后的延迟性酸痛，全面恢复关节活动度",
            category: .yoga,
            durationMinutes: 25,
            calories: 110,
            difficulty: "全阶段",
            coachName: "周骁 · 康复训练师",
            isVipOnly: true,
            accentHexColors: [Color(red: 0.14, green: 0.42, blue: 0.48), Color(red: 0.07, green: 0.19, blue: 0.24)],
            symbolName: "leaf.fill",
            exercises: [
                ExerciseItem(id: "ex-801", name: "鸽子式深度开髋", setsOrDuration: "每侧 60 秒", targetMuscle: "梨状肌 · 臀中肌", tips: "配合慢深腹式呼吸，每次呼气沉降髋部", sfSymbol: "figure.mind.and.body", durationSeconds: 60),
                ExerciseItem(id: "ex-802", name: "仰卧脊柱扭转", setsOrDuration: "每侧 45 秒", targetMuscle: "下背部 · 腹斜肌", tips: "双肩尽量贴地，缓解训练后腰部紧绷", sfSymbol: "figure.cooldown", durationSeconds: 45),
                ExerciseItem(id: "ex-803", name: "股四头肌侧卧拉伸", setsOrDuration: "每侧 45 秒", targetMuscle: "大腿前侧 · 髂腰肌", tips: "轻拉脚背靠近臀部，保持膝盖并拢向后延展", sfSymbol: "leaf.fill", durationSeconds: 45)
            ]
        )
    ]

    public static var featuredCourse: WorkoutCourse {
        courses.first(where: { $0.id == "course-pro-hiit" }) ?? courses[0]
    }
}
#endif
