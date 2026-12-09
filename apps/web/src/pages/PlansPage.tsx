import { CalendarCheck2, CheckCircle2, ChevronRight, Crown, Plus } from 'lucide-react';
import { Link } from 'react-router-dom';
import { FITNESS_COURSES, TRAINING_PROGRAMS } from '../data/fitnessCatalog';
import { useMembershipQuery } from '../hooks/useTradeQueries';
import { useWorkoutStore } from '../store/useWorkoutStore';

export function PlansPage() {
  const { data: membership } = useMembershipQuery();
  const { enrolledProgramIds, toggleProgramEnroll } = useWorkoutStore();
  const isVip = membership?.vip === true;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-white">周期训练计划</h1>
        <p className="mt-1 text-sm text-slate-400">
          科学搭配每周燃脂、力量与恢复节奏，告别盲目零散打卡。
        </p>
      </div>

      <div className="space-y-5">
        {TRAINING_PROGRAMS.map((program) => {
          const enrolled = enrolledProgramIds.includes(program.id);
          const lockedByVip = program.isVipOnly && !isVip;

          return (
            <section
              key={program.id}
              className={`rounded-3xl border border-white/10 bg-gradient-to-br ${program.gradientClass} p-6`}
            >
              <div className="flex flex-col justify-between gap-4 border-b border-white/10 pb-5 sm:flex-row sm:items-center">
                <div className="space-y-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="rounded-full bg-white/10 px-3 py-1 text-xs font-semibold text-volt">
                      {program.goalTag}
                    </span>
                    <span className="rounded-full bg-black/30 px-3 py-1 text-xs text-slate-200">
                      {program.durationWeeks} 周 · 每周 {program.sessionsPerWeek} 练
                    </span>
                    {program.isVipOnly && (
                      <span className="inline-flex items-center gap-1 rounded-full bg-vip-gold/25 px-2.5 py-1 text-xs font-semibold text-vip-gold">
                        <Crown className="h-3 w-3" />
                        {isVip ? 'VIP 已解锁' : 'VIP 专享'}
                      </span>
                    )}
                  </div>

                  <h2 className="text-xl font-extrabold text-white">{program.title}</h2>
                  <p className="text-sm text-slate-300">{program.subtitle}</p>
                </div>

                {lockedByVip ? (
                  <Link
                    to="/membership"
                    className="inline-flex shrink-0 items-center justify-center gap-1.5 rounded-xl bg-vip-gold px-5 py-3 text-xs font-bold text-black transition hover:brightness-105"
                  >
                    <Crown className="h-4 w-4" />
                    开通 VIP 加入计划
                  </Link>
                ) : (
                  <button
                    type="button"
                    onClick={() => toggleProgramEnroll(program.id)}
                    className={`inline-flex shrink-0 items-center justify-center gap-1.5 rounded-xl px-5 py-3 text-xs font-bold transition ${
                      enrolled
                        ? 'border border-emerald-400/50 bg-emerald-500/15 text-emerald-300'
                        : 'bg-volt text-black hover:brightness-105'
                    }`}
                  >
                    {enrolled ? (
                      <>
                        <CheckCircle2 className="h-4 w-4" />
                        已加入计划（点击退出）
                      </>
                    ) : (
                      <>
                        <Plus className="h-4 w-4" />
                        加入训练计划
                      </>
                    )}
                  </button>
                )}
              </div>

              <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                {program.schedule.map((slot) => {
                  const course = FITNESS_COURSES.find((c) => c.id === slot.courseId);
                  return (
                    <Link
                      key={slot.dayLabel}
                      to={`/courses/${slot.courseId}`}
                      className="flex flex-col justify-between rounded-2xl border border-white/10 bg-surface/80 p-4 transition hover:border-volt/50"
                    >
                      <div>
                        <p className="inline-flex items-center gap-1 text-xs font-bold text-volt">
                          <CalendarCheck2 className="h-3.5 w-3.5" />
                          {slot.dayLabel}
                        </p>
                        <p className="mt-1.5 text-sm font-bold text-white">{slot.focusTitle}</p>
                        <p className="mt-1 text-xs text-slate-400">
                          {course ? `${course.title} · ${course.durationMinutes} 分钟` : slot.courseId}
                        </p>
                      </div>
                      <span className="mt-3 inline-flex items-center gap-1 text-xs font-semibold text-slate-300">
                        查看课程 <ChevronRight className="h-3.5 w-3.5" />
                      </span>
                    </Link>
                  );
                })}
              </div>
            </section>
          );
        })}
      </div>
    </div>
  );
}
