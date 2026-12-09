import { CalendarRange, Crown, Dumbbell, Flame, UserRound } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { Link, NavLink } from 'react-router-dom';
import { useMembershipQuery } from '../../hooks/useTradeQueries';
import { useSessionStore } from '../../store/useSessionStore';
import { AccountSwitcherModal } from '../common/AccountSwitcherModal';

const NAV_ITEMS = [
  { to: '/', label: '今日训练', icon: Flame, end: true },
  { to: '/courses', label: '课程库', icon: Dumbbell, end: false },
  { to: '/plans', label: '训练计划', icon: CalendarRange, end: false },
  { to: '/membership', label: '会员中心', icon: Crown, end: false },
  { to: '/profile', label: '我的', icon: UserRound, end: false },
];

export function AppShell({ children }: { children: ReactNode }) {
  const { userId, userNickname } = useSessionStore();
  const { data: membership } = useMembershipQuery();
  const [showAccountModal, setShowAccountModal] = useState(false);

  const isVip = membership?.vip === true;

  return (
    <div className="min-h-screen bg-obsidian text-slate-100 pb-20 md:pb-0">
      <header className="sticky top-0 z-40 border-b border-white/10 bg-obsidian/85 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
          <div className="flex items-center gap-8">
            <Link to="/" className="flex items-center gap-2.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-volt text-black shadow-lg shadow-volt/20">
                <Flame className="h-5 w-5" />
              </span>
              <div>
                <span className="text-base font-black tracking-tight text-white">KappFit</span>
                <span className="ml-1.5 rounded bg-white/10 px-1.5 py-0.5 text-[10px] font-semibold text-slate-300">
                  WEB
                </span>
              </div>
            </Link>

            <nav className="hidden items-center gap-1 md:flex" aria-label="主导航">
              {NAV_ITEMS.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.end}
                    className={({ isActive }) =>
                      `inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-sm font-semibold transition ${
                        isActive
                          ? 'bg-white/10 text-volt'
                          : 'text-slate-300 hover:bg-white/5 hover:text-white'
                      }`
                    }
                  >
                    <Icon className="h-4 w-4" />
                    {item.label}
                  </NavLink>
                );
              })}
            </nav>
          </div>

          <div className="flex items-center gap-2.5">
            <Link
              to="/membership"
              className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-bold transition ${
                isVip
                  ? 'bg-vip-gold text-black shadow-md shadow-vip-gold/20'
                  : 'border border-vip-gold/50 bg-vip-gold/10 text-vip-gold hover:bg-vip-gold/20'
              }`}
            >
              <Crown className="h-3.5 w-3.5" />
              {isVip && membership ? `VIP · ${membership.remainingDays}天` : '开通 VIP'}
            </Link>

            <button
              type="button"
              onClick={() => setShowAccountModal(true)}
              className="inline-flex items-center gap-2 rounded-full border border-white/10 bg-surface px-3 py-1.5 text-xs font-semibold text-slate-200 transition hover:border-white/25"
            >
              <UserRound className="h-3.5 w-3.5 text-volt" />
              <span className="max-w-[96px] truncate">{userNickname}</span>
              <span className="hidden font-mono text-[11px] text-slate-400 sm:inline">
                ({userId})
              </span>
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-4 py-6 sm:px-6">{children}</main>

      {/* Mobile bottom tab bar */}
      <nav
        className="fixed inset-x-0 bottom-0 z-40 flex items-center justify-around border-t border-white/10 bg-surface/95 py-2 backdrop-blur-md md:hidden"
        aria-label="移动端底部导航"
      >
        {NAV_ITEMS.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) =>
                `flex flex-col items-center gap-0.5 px-2 py-1 text-[11px] font-semibold ${
                  isActive ? 'text-volt' : 'text-slate-400'
                }`
              }
            >
              <Icon className="h-5 w-5" />
              {item.label}
            </NavLink>
          );
        })}
      </nav>

      {showAccountModal && <AccountSwitcherModal onClose={() => setShowAccountModal(false)} />}
    </div>
  );
}
