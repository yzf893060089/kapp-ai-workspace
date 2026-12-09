import { Crown, Heart, Search } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { CourseCard } from '../components/fitness/CourseCard';
import { FITNESS_COURSES } from '../data/fitnessCatalog';
import { useMembershipQuery } from '../hooks/useTradeQueries';
import { useWorkoutStore } from '../store/useWorkoutStore';
import type { WorkoutCategory } from '../types/fitness';

const CATEGORIES: WorkoutCategory[] = [
  '全部',
  '减脂HIIT',
  '力量增肌',
  '瑜伽拉伸',
  '核心塑形',
  '有氧耐力',
];

type AccessFilter = 'ALL' | 'FREE' | 'VIP' | 'FAVORITE';

export function CoursesPage() {
  const { data: membership } = useMembershipQuery();
  const favoriteIds = useWorkoutStore((s) => s.favoriteCourseIds);
  const [category, setCategory] = useState<WorkoutCategory>('全部');
  const [accessFilter, setAccessFilter] = useState<AccessFilter>('ALL');
  const [search, setSearch] = useState('');

  const isVip = membership?.vip === true;

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return FITNESS_COURSES.filter((course) => {
      if (category !== '全部' && course.category !== category) return false;
      if (accessFilter === 'FREE' && course.isVipOnly) return false;
      if (accessFilter === 'VIP' && !course.isVipOnly) return false;
      if (accessFilter === 'FAVORITE' && !favoriteIds.includes(course.id)) return false;
      if (q) {
        const haystack = `${course.title} ${course.subtitle} ${course.coachName} ${course.category}`.toLowerCase();
        if (!haystack.includes(q)) return false;
      }
      return true;
    });
  }, [category, accessFilter, favoriteIds, search]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-black text-white">运动健身课程库</h1>
          <p className="mt-1 text-sm text-slate-400">
            覆盖 HIIT 刷脂、哑铃力量雕刻、核心稳定与跑后修复，支持在线跟练计时。
          </p>
        </div>

        {!isVip && (
          <Link
            to="/membership"
            className="inline-flex items-center gap-1.5 self-start rounded-xl border border-vip-gold/50 bg-vip-gold/15 px-3.5 py-2 text-xs font-bold text-vip-gold hover:bg-vip-gold/25"
          >
            <Crown className="h-4 w-4" />
            开通 VIP 解锁全部 6 节专业课
          </Link>
        )}
      </div>

      {/* Filter Bar */}
      <div className="space-y-3 rounded-2xl border border-white/10 bg-surface p-4">
        <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="搜索课程名称、目标肌群或教练（如：HIIT、哑铃、林悦）"
              className="w-full rounded-xl border border-white/10 bg-elevated py-2.5 pl-9 pr-4 text-sm text-white placeholder:text-slate-500 focus:border-volt focus:outline-none"
            />
          </div>

          <div className="flex flex-wrap gap-2">
            {(
              [
                { key: 'ALL', label: '全部权限' },
                { key: 'FREE', label: '仅看免费' },
                { key: 'VIP', label: 'VIP 专属' },
                { key: 'FAVORITE', label: '我的收藏' },
              ] as const
            ).map((item) => (
              <button
                key={item.key}
                type="button"
                onClick={() => setAccessFilter(item.key)}
                className={`inline-flex items-center gap-1 rounded-xl px-3 py-2 text-xs font-semibold transition ${
                  accessFilter === item.key
                    ? 'bg-vip-gold text-black'
                    : 'border border-white/10 bg-elevated text-slate-300 hover:text-white'
                }`}
              >
                {item.key === 'FAVORITE' && <Heart className="h-3 w-3" />}
                {item.label}
              </button>
            ))}
          </div>
        </div>

        <div className="flex flex-wrap gap-2">
          {CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setCategory(cat)}
              className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                category === cat
                  ? 'bg-volt text-black'
                  : 'bg-elevated text-slate-300 hover:bg-white/10 hover:text-white'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      </div>

      {/* Results */}
      {filtered.length === 0 ? (
        <div className="rounded-2xl border border-white/10 bg-surface py-16 text-center">
          <p className="text-base font-bold text-white">没有找到匹配的课程</p>
          <p className="mt-1 text-xs text-slate-400">可尝试清空搜索词或切换回「全部」类目。</p>
          <button
            type="button"
            onClick={() => {
              setCategory('全部');
              setAccessFilter('ALL');
              setSearch('');
            }}
            className="mt-4 rounded-xl bg-volt px-4 py-2 text-xs font-bold text-black"
          >
            重置筛选条件
          </button>
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {filtered.map((course) => (
            <CourseCard key={course.id} course={course} isVipUser={isVip} />
          ))}
        </div>
      )}
    </div>
  );
}
