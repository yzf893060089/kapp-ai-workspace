import { ArrowLeft, Clock, Crown, Dumbbell, Flame, Heart, Lock, Play, Unlock } from 'lucide-react';
import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { WorkoutPlayerModal } from '../components/fitness/WorkoutPlayerModal';
import { FITNESS_COURSES } from '../data/fitnessCatalog';
import { useMembershipQuery } from '../hooks/useTradeQueries';
import { useWorkoutStore } from '../store/useWorkoutStore';

export function CourseDetailPage() {
  const { courseId } = useParams<{ courseId: string }>();
  const { data: membership } = useMembershipQuery();
  const { favoriteCourseIds, toggleFavorite } = useWorkoutStore();
  const [showPlayer, setShowPlayer] = useState(false);

  const course = FITNESS_COURSES.find((c) => c.id === courseId);
  if (!course) {
    return (
      <div className="rounded-2xl border border-white/10 bg-surface p-10 text-center">
        <h1 className="text-xl font-bold text-white">课程不存在或已下线</h1>
        <Link
          to="/courses"
          className="mt-4 inline-flex items-center gap-1.5 rounded-xl bg-volt px-4 py-2 text-sm font-bold text-black"
        >
          返回课程库
        </Link>
      </div>
    );
  }

  const isVip = membership?.vip === true;
  const isUnlocked = !course.isVipOnly || isVip;
  const isFavorited = favoriteCourseIds.includes(course.id);

  return (
    <div className="space-y-6">
      <Link
        to="/courses"
        className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-300 hover:text-volt"
      >
        <ArrowLeft className="h-4 w-4" />
        返回课程库
      </Link>

      {/* Course Hero */}
      <div
        className={`rounded-3xl border border-white/15 bg-gradient-to-br ${course.gradientClass} p-6 sm:p-8`}
      >
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            {!course.isVipOnly ? (
              <span className="rounded-full bg-emerald-400/20 px-3 py-1 text-xs font-semibold text-emerald-300">
                免费跟练
              </span>
            ) : isUnlocked ? (
              <span className="inline-flex items-center gap-1 rounded-full bg-volt/25 px-3 py-1 text-xs font-semibold text-volt">
                <Unlock className="h-3.5 w-3.5" />
                VIP 已解锁
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 rounded-full bg-vip-gold/25 px-3 py-1 text-xs font-semibold text-vip-gold">
                <Crown className="h-3.5 w-3.5" />
                VIP 专属课程
              </span>
            )}
            <span className="rounded-full bg-black/35 px-3 py-1 text-xs font-medium text-white">
              {course.category} · {course.difficulty}
            </span>
          </div>

          <button
            type="button"
            onClick={() => toggleFavorite(course.id)}
            className="inline-flex items-center gap-1.5 rounded-full bg-black/35 px-3 py-1.5 text-xs font-semibold text-white hover:bg-black/50"
          >
            <Heart className={`h-4 w-4 ${isFavorited ? 'fill-rose-500 text-rose-500' : ''}`} />
            {isFavorited ? '已收藏' : '收藏课程'}
          </button>
        </div>

        <h1 className="mt-4 text-2xl font-black text-white sm:text-3xl">{course.title}</h1>
        <p className="mt-2 max-w-2xl text-sm text-white/85 sm:text-base">{course.subtitle}</p>
        <p className="mt-3 text-xs font-medium text-volt">
          主带教练：{course.coachName}（{course.coachTitle}）
        </p>

        <div className="mt-6 grid grid-cols-3 gap-3 sm:max-w-lg">
          <div className="rounded-2xl bg-black/30 p-3 backdrop-blur-sm">
            <p className="flex items-center gap-1 text-xs text-slate-300">
              <Clock className="h-3.5 w-3.5 text-volt" /> 时长
            </p>
            <p className="tabular-nums mt-1 text-lg font-extrabold text-white">
              {course.durationMinutes} 分钟
            </p>
          </div>
          <div className="rounded-2xl bg-black/30 p-3 backdrop-blur-sm">
            <p className="flex items-center gap-1 text-xs text-slate-300">
              <Flame className="h-3.5 w-3.5 text-orange-400" /> 预估燃脂
            </p>
            <p className="tabular-nums mt-1 text-lg font-extrabold text-white">
              {course.calories} kcal
            </p>
          </div>
          <div className="rounded-2xl bg-black/30 p-3 backdrop-blur-sm">
            <p className="flex items-center gap-1 text-xs text-slate-300">
              <Dumbbell className="h-3.5 w-3.5 text-sky-400" /> 所需器械
            </p>
            <p className="mt-1 truncate text-sm font-bold text-white">{course.equipment}</p>
          </div>
        </div>
      </div>

      {/* Exercise Breakdown + Sticky CTA */}
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-3 lg:col-span-2">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-bold text-white">
              训练动作编排（{course.exercises.length} 组）
            </h2>
            {!isUnlocked && (
              <span className="inline-flex items-center gap-1 text-xs font-semibold text-vip-gold">
                <Lock className="h-3.5 w-3.5" />
                开通 VIP 后可启动跟练计时器
              </span>
            )}
          </div>

          {course.exercises.map((item, idx) => (
            <div
              key={item.id}
              className="flex items-start gap-4 rounded-2xl border border-white/10 bg-surface p-4"
            >
              <span
                className={`tabular-nums flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-extrabold text-black ${
                  isUnlocked ? 'bg-volt' : 'bg-vip-gold'
                }`}
              >
                {idx + 1}
              </span>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h3 className="text-sm font-bold text-white">{item.name}</h3>
                  <span className="tabular-nums rounded-lg bg-elevated px-2.5 py-1 text-xs font-semibold text-volt">
                    {item.setsOrDuration}
                  </span>
                </div>
                <p className="mt-1 text-xs font-medium text-slate-300">
                  目标肌群：{item.targetMuscle}
                </p>
                <p className="mt-1 text-xs leading-relaxed text-slate-400">{item.tips}</p>
              </div>
            </div>
          ))}
        </div>

        <div className="h-fit rounded-2xl border border-white/10 bg-surface p-5 lg:sticky lg:top-24">
          <h3 className="text-base font-bold text-white">
            {isUnlocked ? '准备好开始今天这一练了吗？' : '此课程为 VIP 专属训练'}
          </h3>
          <p className="mt-2 text-xs leading-relaxed text-slate-400">
            {isUnlocked
              ? '启动后将进入全屏互动计时器，逐步引导动作节奏，并在完成后自动计入今日燃脂与打卡记录。'
              : '开通 KappFit VIP 会员即可解锁本课程与全部高阶周期训练，支持支付宝或微信支付即时开通。'}
          </p>

          {isUnlocked ? (
            <button
              type="button"
              onClick={() => setShowPlayer(true)}
              className="mt-5 flex w-full items-center justify-center gap-2 rounded-xl bg-volt py-3.5 text-sm font-bold text-black transition hover:brightness-105"
            >
              <Play className="h-4 w-4 fill-current" />
              开始跟练（互动计时器）
            </button>
          ) : (
            <Link
              to="/membership"
              className="mt-5 flex w-full items-center justify-center gap-2 rounded-xl bg-vip-gold py-3.5 text-sm font-bold text-black transition hover:brightness-105"
            >
              <Crown className="h-4 w-4" />
              开通 VIP 解锁专业课程
            </Link>
          )}
        </div>
      </div>

      {showPlayer && <WorkoutPlayerModal course={course} onClose={() => setShowPlayer(false)} />}
    </div>
  );
}
