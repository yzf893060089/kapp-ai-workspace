import { Clock, Crown, Flame, Heart, Lock, Unlock } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useWorkoutStore } from '../../store/useWorkoutStore';
import type { WorkoutCourse } from '../../types/fitness';

interface CourseCardProps {
  course: WorkoutCourse;
  isVipUser: boolean;
}

export function CourseCard({ course, isVipUser }: CourseCardProps) {
  const favoriteIds = useWorkoutStore((s) => s.favoriteCourseIds);
  const toggleFavorite = useWorkoutStore((s) => s.toggleFavorite);
  const isFavorited = favoriteIds.includes(course.id);
  const isUnlocked = !course.isVipOnly || isVipUser;

  return (
    <div className="group flex flex-col overflow-hidden rounded-2xl border border-white/10 bg-surface transition hover:border-white/20 hover:bg-elevated/80">
      <Link to={`/courses/${course.id}`} className="block">
        <div
          className={`relative flex h-36 flex-col justify-between bg-gradient-to-br ${course.gradientClass} p-4`}
        >
          <div className="flex items-center justify-between gap-2">
            {!course.isVipOnly ? (
              <span className="inline-flex items-center gap-1 rounded-full bg-emerald-400/20 px-2.5 py-1 text-xs font-semibold text-emerald-300">
                免费跟练
              </span>
            ) : isUnlocked ? (
              <span className="inline-flex items-center gap-1 rounded-full bg-volt/20 px-2.5 py-1 text-xs font-semibold text-volt">
                <Unlock className="h-3 w-3" />
                VIP 已解锁
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 rounded-full bg-vip-gold/25 px-2.5 py-1 text-xs font-semibold text-vip-gold">
                <Crown className="h-3 w-3" />
                VIP 专属
              </span>
            )}

            <span className="rounded-full bg-black/40 px-2.5 py-1 text-xs font-medium text-slate-200">
              {course.difficulty}
            </span>
          </div>

          <div>
            <p className="text-xs font-medium text-white/75">{course.category}</p>
            <h3 className="mt-0.5 line-clamp-1 text-base font-bold text-white group-hover:text-volt">
              {course.title}
            </h3>
          </div>
        </div>
      </Link>

      <div className="flex flex-1 flex-col justify-between gap-3 p-4">
        <p className="line-clamp-2 text-xs leading-relaxed text-slate-400">{course.subtitle}</p>

        <div className="flex items-center justify-between border-t border-white/5 pt-3">
          <div className="flex items-center gap-3 text-xs text-slate-300">
            <span className="tabular-nums inline-flex items-center gap-1">
              <Clock className="h-3.5 w-3.5 text-slate-400" />
              {course.durationMinutes} 分钟
            </span>
            <span className="tabular-nums inline-flex items-center gap-1">
              <Flame className="h-3.5 w-3.5 text-orange-400" />
              {course.calories} kcal
            </span>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => toggleFavorite(course.id)}
              aria-label={isFavorited ? '取消收藏课程' : '收藏课程'}
              className="rounded-lg p-1.5 text-slate-400 transition hover:bg-white/10 hover:text-rose-400"
            >
              <Heart className={`h-4 w-4 ${isFavorited ? 'fill-rose-500 text-rose-500' : ''}`} />
            </button>
            <Link
              to={`/courses/${course.id}`}
              className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                isUnlocked
                  ? 'bg-volt text-black hover:brightness-105'
                  : 'bg-vip-gold/15 text-vip-gold hover:bg-vip-gold/25'
              }`}
            >
              {!isUnlocked && <Lock className="h-3 w-3" />}
              {isUnlocked ? '去训练' : 'VIP 解锁'}
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
