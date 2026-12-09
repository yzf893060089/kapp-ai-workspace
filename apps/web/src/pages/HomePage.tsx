import { ArrowRight, CalendarRange, Crown, Flame, Play, Sparkles, Trophy } from 'lucide-react';
import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import { ActivityRing } from '../components/fitness/ActivityRing';
import { CourseCard } from '../components/fitness/CourseCard';
import { FITNESS_COURSES } from '../data/fitnessCatalog';
import { useMembershipQuery } from '../hooks/useTradeQueries';
import { useSessionStore } from '../store/useSessionStore';
import { useWorkoutStore } from '../store/useWorkoutStore';

export function HomePage() {
  const { userNickname } = useSessionStore();
  const { data: membership } = useMembershipQuery();
  const { completedLogs, dailyCalorieGoal, weeklyMinuteGoal } = useWorkoutStore();

  const isVip = membership?.vip === true;
  const featuredCourse =
    FITNESS_COURSES.find((c) => c.id === 'course-pro-hiit') ?? FITNESS_COURSES[0];

  const stats = useMemo(() => {
    const todayPrefix = new Date().toISOString().slice(0, 10);
    const sevenDaysAgo = Date.now() - 7 * 24 * 60 * 60 * 1000;

    let todayCalories = 0;
    let weeklyMinutes = 0;
    const activeDays = new Set<string>();

    for (const log of completedLogs) {
      const dayKey = log.completedAt.slice(0, 10);
      activeDays.add(dayKey);
      if (dayKey === todayPrefix) {
        todayCalories += log.calories;
      }
      const ts = Date.parse(log.completedAt);
      if (!Number.isNaN(ts) && ts >= sevenDaysAgo) {
        weeklyMinutes += log.durationMinutes;
      }
    }

    return {
      todayCalories,
      weeklyMinutes,
      streakDays: Math.max(activeDays.size, 1),
      weeklyCount: completedLogs.length,
    };
  }, [completedLogs]);

  return (
    <div className="space-y-8">
      {/* Hero Banner */}
      <section className="relative overflow-hidden rounded-3xl border border-white/10 bg-gradient-to-br from-elevated via-surface to-obsidian p-6 sm:p-8">
        <div className="relative z-10 flex flex-col justify-between gap-6 lg:flex-row lg:items-center">
          <div className="max-w-2xl space-y-3">
            <div className="inline-flex items-center gap-2 rounded-full border border-volt/30 bg-volt/10 px-3 py-1 text-xs font-semibold text-volt">
              <Sparkles className="h-3.5 w-3.5" />
              今日推荐 · 居家 / 健身房通用计划
            </div>
            <h1 className="text-2xl font-black tracking-tight text-white sm:text-4xl">
              Hi，{userNickname} — 把每一次汗水都算进进步里
            </h1>
            <p className="text-sm leading-relaxed text-slate-300 sm:text-base">
              今日已累计完成{' '}
              <span className="tabular-nums font-bold text-volt">{stats.todayCalories} kcal</span>{' '}
              燃脂训练。点击下方课程即可开启实时互动计时器并自动更新运动看板。
            </p>
            <div className="flex flex-wrap gap-3 pt-2">
              <Link
                to={`/courses/${featuredCourse.id}`}
                className="inline-flex items-center gap-2 rounded-xl bg-volt px-5 py-3 text-sm font-bold text-black transition hover:brightness-105"
              >
                <Play className="h-4 w-4 fill-current" />
                今日主推：{featuredCourse.title}
              </Link>
              <Link
                to="/plans"
                className="inline-flex items-center gap-2 rounded-xl border border-white/15 bg-white/5 px-5 py-3 text-sm font-semibold text-white transition hover:bg-white/10"
              >
                <CalendarRange className="h-4 w-4 text-volt" />
                查看周期训练营
              </Link>
            </div>
          </div>

          {/* VIP Promo Card */}
          <div className="w-full max-w-sm rounded-2xl border border-vip-gold/35 bg-gradient-to-br from-vip-gold/15 via-surface to-obsidian p-5">
            <div className="flex items-center justify-between">
              <span className="inline-flex items-center gap-1.5 text-sm font-bold text-vip-gold">
                <Crown className="h-4 w-4" />
                {isVip ? 'KappFit VIP 生效中' : 'KappFit PRO 会员'}
              </span>
              <span className="rounded-full bg-vip-gold/20 px-2.5 py-0.5 text-[11px] font-semibold text-vip-gold">
                {isVip ? `剩余 ${membership?.remainingDays ?? 0} 天` : '首月仅 ¥15'}
              </span>
            </div>
            <p className="mt-2 text-xs leading-relaxed text-slate-300">
              {isVip
                ? '您已解锁全站 10 节专业课程（含 6 节 VIP 高阶 HIIT 与力量雕刻训练）。'
                : '开通会员立即解锁全部 HIIT 后燃、哑铃增肌、脊柱修复 VIP 课程，支持支付宝与微信支付。'}
            </p>
            <Link
              to="/membership"
              className="mt-4 inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-vip-gold py-2.5 text-xs font-bold text-black transition hover:brightness-105"
            >
              {isVip ? '管理会员与订阅' : '立即开通 VIP 会员'}
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
        </div>
      </section>

      {/* Activity Rings */}
      <section aria-labelledby="activity-dashboard-heading">
        <div className="mb-3 flex items-center justify-between">
          <h2
            id="activity-dashboard-heading"
            className="flex items-center gap-2 text-lg font-bold text-white"
          >
            <Flame className="h-5 w-5 text-volt" />
            今日与本周训练看板
          </h2>
          <Link to="/profile" className="text-xs font-semibold text-volt hover:underline">
            查看全部 {stats.weeklyCount} 条打卡记录 →
          </Link>
        </div>

        <div className="grid gap-4 md:grid-cols-3">
          <ActivityRing
            label="今日消耗热量"
            valueText={`${stats.todayCalories}`}
            unitText={`/ ${dailyCalorieGoal} kcal`}
            progress={stats.todayCalories / dailyCalorieGoal}
            color="#C8FF2E"
          />
          <ActivityRing
            label="本周有效训练时长"
            valueText={`${stats.weeklyMinutes}`}
            unitText={`/ ${weeklyMinuteGoal} 分钟`}
            progress={stats.weeklyMinutes / weeklyMinuteGoal}
            color="#F5C451"
          />
          <ActivityRing
            label="活跃打卡节奏"
            valueText={`${stats.streakDays} 天`}
            unitText={`累计完成 ${stats.weeklyCount} 节课程`}
            progress={Math.min(stats.streakDays / 7, 1)}
            color="#34D399"
          />
        </div>
      </section>

      {/* Curated Courses */}
      <section aria-labelledby="curated-courses-heading">
        <div className="mb-4 flex items-center justify-between">
          <div>
            <h2 id="curated-courses-heading" className="flex items-center gap-2 text-lg font-bold text-white">
              <Trophy className="h-5 w-5 text-vip-gold" />
              精选热门训练课程
            </h2>
            <p className="text-xs text-slate-400">
              VIP 课程随右侧账号会员状态实时联动解锁
            </p>
          </div>
          <Link
            to="/courses"
            className="inline-flex items-center gap-1 text-xs font-semibold text-volt hover:underline"
          >
            浏览全部 10 节课程
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {FITNESS_COURSES.slice(0, 6).map((course) => (
            <CourseCard key={course.id} course={course} isVipUser={isVip} />
          ))}
        </div>
      </section>
    </div>
  );
}
