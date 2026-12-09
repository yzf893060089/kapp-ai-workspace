import { CheckCircle2, Pause, Play, SkipBack, SkipForward, X } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useWorkoutStore } from '../../store/useWorkoutStore';
import type { WorkoutCourse } from '../../types/fitness';
import { formatCountdownSeconds } from '../../utils/date';

interface WorkoutPlayerModalProps {
  course: WorkoutCourse;
  onClose: () => void;
}

export function WorkoutPlayerModal({ course, onClose }: WorkoutPlayerModalProps) {
  const recordCompletion = useWorkoutStore((s) => s.recordWorkoutCompletion);
  const [index, setIndex] = useState(0);
  const [remainingSeconds, setRemainingSeconds] = useState(
    course.exercises[0]?.durationSeconds ?? 45,
  );
  const [isRunning, setIsRunning] = useState(true);
  const [isFinished, setIsFinished] = useState(false);
  const [recorded, setRecorded] = useState(false);

  const currentExercise = course.exercises[index] ?? course.exercises[0];
  const totalSeconds = currentExercise?.durationSeconds ?? 45;
  const progress = Math.max(0, Math.min(1, remainingSeconds / Math.max(totalSeconds, 1)));

  const handleCompleteWorkout = () => {
    setIsRunning(false);
    setIsFinished(true);
    if (!recorded) {
      recordCompletion(course);
      setRecorded(true);
    }
  };

  const goToIndex = (nextIdx: number) => {
    if (nextIdx >= course.exercises.length) {
      handleCompleteWorkout();
      return;
    }
    const clamped = Math.max(0, nextIdx);
    setIndex(clamped);
    setRemainingSeconds(course.exercises[clamped].durationSeconds);
  };

  useEffect(() => {
    if (!isRunning || isFinished) return;
    const timer = window.setInterval(() => {
      setRemainingSeconds((prev) => {
        if (prev > 1) return prev - 1;
        return 0;
      });
    }, 1000);
    return () => window.clearInterval(timer);
  }, [isRunning, isFinished]);

  useEffect(() => {
    if (remainingSeconds === 0 && isRunning && !isFinished) {
      goToIndex(index + 1);
    }
  }, [remainingSeconds, isRunning, isFinished, index]);

  const radius = 78;
  const circumference = 2 * Math.PI * radius;
  const strokeDashoffset = circumference * (1 - progress);

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4 backdrop-blur-sm">
      <div className="relative w-full max-w-lg rounded-3xl border border-white/15 bg-surface p-6 shadow-2xl">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-volt">KappFit 互动跟练</p>
            <h3 className="text-lg font-bold text-white">{course.title}</h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="退出训练播放器"
            className="rounded-full bg-white/5 p-2 text-slate-400 transition hover:bg-white/10 hover:text-white"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {isFinished ? (
          <div className="my-8 flex flex-col items-center text-center">
            <div className="flex h-20 w-20 items-center justify-center rounded-full bg-volt/15 text-volt">
              <CheckCircle2 className="h-11 w-11" />
            </div>
            <h4 className="mt-4 text-2xl font-extrabold text-white">训练打卡成功！</h4>
            <p className="mt-2 text-sm text-slate-300">
              本次完成「{course.title}」（{course.durationMinutes} 分钟），已记录消耗{' '}
              <span className="font-bold text-volt">{course.calories} kcal</span> 并更新今日活跃环。
            </p>
            <button
              type="button"
              onClick={onClose}
              className="mt-6 w-full rounded-xl bg-volt py-3 text-sm font-bold text-black transition hover:brightness-105"
            >
              返回课程页
            </button>
          </div>
        ) : (
          <div className="mt-6 flex flex-col items-center">
            <span className="rounded-full bg-elevated px-3 py-1 text-xs font-semibold text-volt">
              动作 {index + 1} / {course.exercises.length} · {currentExercise.setsOrDuration}
            </span>

            <div className="relative my-6 flex h-44 w-44 items-center justify-center">
              <svg className="h-44 w-44 -rotate-90" viewBox="0 0 180 180">
                <circle
                  cx="90"
                  cy="90"
                  r={radius}
                  fill="none"
                  stroke="rgba(255,255,255,0.08)"
                  strokeWidth="10"
                />
                <circle
                  cx="90"
                  cy="90"
                  r={radius}
                  fill="none"
                  stroke="#C8FF2E"
                  strokeWidth="10"
                  strokeLinecap="round"
                  strokeDasharray={circumference}
                  strokeDashoffset={strokeDashoffset}
                  className="transition-all duration-300"
                />
              </svg>
              <div className="absolute text-center">
                <p className="tabular-nums text-4xl font-black text-white">
                  {formatCountdownSeconds(remainingSeconds)}
                </p>
                <p className="mt-1 text-xs text-slate-400">{currentExercise.targetMuscle}</p>
              </div>
            </div>

            <div className="w-full rounded-2xl border border-white/10 bg-elevated/60 p-4 text-center">
              <h4 className="text-lg font-bold text-white">{currentExercise.name}</h4>
              <p className="mt-1 text-xs leading-relaxed text-slate-300">{currentExercise.tips}</p>
            </div>

            <div className="mt-6 flex w-full items-center gap-3">
              <button
                type="button"
                onClick={() => goToIndex(index - 1)}
                disabled={index === 0}
                className="flex h-12 w-12 items-center justify-center rounded-xl border border-white/10 bg-elevated text-slate-200 transition hover:bg-white/10 disabled:opacity-40"
                aria-label="上一动作"
              >
                <SkipBack className="h-5 w-5" />
              </button>

              <button
                type="button"
                onClick={() => setIsRunning((prev) => !prev)}
                className="flex flex-1 items-center justify-center gap-2 rounded-xl border border-white/10 bg-elevated py-3 text-sm font-bold text-white transition hover:bg-white/10"
              >
                {isRunning ? <Pause className="h-4 w-4" /> : <Play className="h-4 w-4" />}
                {isRunning ? '暂停计时' : '继续训练'}
              </button>

              <button
                type="button"
                onClick={() => goToIndex(index + 1)}
                className="flex flex-1 items-center justify-center gap-2 rounded-xl bg-volt py-3 text-sm font-bold text-black transition hover:brightness-105"
              >
                <SkipForward className="h-4 w-4" />
                {index + 1 < course.exercises.length ? '下一动作' : '完成并打卡'}
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
