export type WorkoutCategory =
  | '全部'
  | '减脂HIIT'
  | '力量增肌'
  | '瑜伽拉伸'
  | '核心塑形'
  | '有氧耐力';

export type DifficultyLevel = '入门 K1' | '进阶 K2' | '高阶 K3' | '挑战 K4' | '全阶段';

export interface ExerciseItem {
  id: string;
  name: string;
  setsOrDuration: string;
  targetMuscle: string;
  tips: string;
  durationSeconds: number;
}

export interface WorkoutCourse {
  id: string;
  title: string;
  subtitle: string;
  category: Exclude<WorkoutCategory, '全部'>;
  durationMinutes: number;
  calories: number;
  difficulty: DifficultyLevel;
  equipment: string;
  coachName: string;
  coachTitle: string;
  isVipOnly: boolean;
  gradientClass: string;
  exercises: ExerciseItem[];
}

export interface ProgramWeekDay {
  dayLabel: string;
  focusTitle: string;
  courseId: string;
}

export interface TrainingProgram {
  id: string;
  title: string;
  subtitle: string;
  durationWeeks: number;
  sessionsPerWeek: number;
  goalTag: string;
  isVipOnly: boolean;
  gradientClass: string;
  schedule: ProgramWeekDay[];
}

export interface CompletedWorkoutLog {
  id: string;
  courseId: string;
  courseTitle: string;
  category: Exclude<WorkoutCategory, '全部'>;
  durationMinutes: number;
  calories: number;
  completedAt: string; // ISO string
}
