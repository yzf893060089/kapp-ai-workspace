import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { CompletedWorkoutLog, WorkoutCourse } from '../types/fitness';

function daysAgoIso(days: number, hour = 19): string {
  const d = new Date();
  d.setDate(d.getDate() - days);
  d.setHours(hour, 30, 0, 0);
  return d.toISOString();
}

const SEED_LOGS: CompletedWorkoutLog[] = [
  {
    id: 'seed-log-1',
    courseId: 'course-zero-tabata',
    courseTitle: '零器械燃脂 TABATA 入门',
    category: '减脂HIIT',
    durationMinutes: 18,
    calories: 210,
    completedAt: daysAgoIso(0, 8),
  },
  {
    id: 'seed-log-2',
    courseId: 'course-morning-stretch',
    courseTitle: '晨间唤醒动态拉伸',
    category: '瑜伽拉伸',
    durationMinutes: 12,
    calories: 80,
    completedAt: daysAgoIso(1, 7),
  },
  {
    id: 'seed-log-3',
    courseId: 'course-core-base',
    courseTitle: '居家核心基础稳定训练',
    category: '核心塑形',
    durationMinutes: 15,
    calories: 130,
    completedAt: daysAgoIso(2, 20),
  },
];

interface WorkoutState {
  dailyCalorieGoal: number;
  weeklyMinuteGoal: number;
  completedLogs: CompletedWorkoutLog[];
  favoriteCourseIds: string[];
  enrolledProgramIds: string[];
  recordWorkoutCompletion: (course: WorkoutCourse) => void;
  toggleFavorite: (courseId: string) => void;
  toggleProgramEnroll: (programId: string) => void;
  resetDemoLogs: () => void;
}

export const useWorkoutStore = create<WorkoutState>()(
  persist(
    (set) => ({
      dailyCalorieGoal: 600,
      weeklyMinuteGoal: 240,
      completedLogs: SEED_LOGS,
      favoriteCourseIds: ['course-pro-hiit', 'course-zero-tabata'],
      enrolledProgramIds: ['prog-fat-burn-21'],
      recordWorkoutCompletion: (course) =>
        set((state) => ({
          completedLogs: [
            {
              id: `log-${Date.now()}`,
              courseId: course.id,
              courseTitle: course.title,
              category: course.category,
              durationMinutes: course.durationMinutes,
              calories: course.calories,
              completedAt: new Date().toISOString(),
            },
            ...state.completedLogs,
          ],
        })),
      toggleFavorite: (courseId) =>
        set((state) => {
          const exists = state.favoriteCourseIds.includes(courseId);
          return {
            favoriteCourseIds: exists
              ? state.favoriteCourseIds.filter((id) => id !== courseId)
              : [...state.favoriteCourseIds, courseId],
          };
        }),
      toggleProgramEnroll: (programId) =>
        set((state) => {
          const exists = state.enrolledProgramIds.includes(programId);
          return {
            enrolledProgramIds: exists
              ? state.enrolledProgramIds.filter((id) => id !== programId)
              : [...state.enrolledProgramIds, programId],
          };
        }),
      resetDemoLogs: () =>
        set({
          completedLogs: SEED_LOGS,
        }),
    }),
    {
      name: 'kapp-web-workout-v1',
    },
  ),
);
