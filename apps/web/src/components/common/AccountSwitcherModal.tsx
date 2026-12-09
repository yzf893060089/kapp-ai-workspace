import { CheckCircle2, UserRound, X } from 'lucide-react';
import { useState } from 'react';
import { DEMO_ACCOUNT_PRESETS, useSessionStore } from '../../store/useSessionStore';

interface AccountSwitcherModalProps {
  onClose: () => void;
}

export function AccountSwitcherModal({ onClose }: AccountSwitcherModalProps) {
  const { userId, userNickname, switchUser } = useSessionStore();
  const [customId, setCustomId] = useState(userId);
  const [customNickname, setCustomNickname] = useState(userNickname);

  const handleSelectPreset = (id: string, nickname: string) => {
    switchUser(id, nickname);
    onClose();
  };

  const handleCustomSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!customId.trim()) return;
    switchUser(customId.trim(), customNickname.trim() || customId.trim());
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md rounded-3xl border border-white/15 bg-surface p-6 shadow-2xl">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <UserRound className="h-5 w-5 text-volt" />
            <h3 className="text-lg font-bold text-white">切换 C 端体验账号</h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭账号切换弹窗"
            className="rounded-full bg-white/5 p-1.5 text-slate-400 hover:text-white"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <p className="mt-2 text-xs text-slate-400">
          切换后会自动更新请求头 <code className="text-slate-200">X-User-Id</code> 并实时向交易后端同步会员权益与订单状态。
        </p>

        <div className="mt-4 space-y-2.5">
          {DEMO_ACCOUNT_PRESETS.map((preset) => {
            const active = preset.userId === userId;
            return (
              <button
                key={preset.userId}
                type="button"
                onClick={() => handleSelectPreset(preset.userId, preset.nickname)}
                className={`flex w-full items-center justify-between rounded-2xl border p-3.5 text-left transition ${
                  active
                    ? 'border-volt bg-volt/10'
                    : 'border-white/10 bg-elevated/60 hover:border-white/25'
                }`}
              >
                <div>
                  <p className="text-sm font-bold text-white">
                    {preset.nickname}{' '}
                    <span className="font-mono text-xs font-normal text-slate-400">
                      ({preset.userId})
                    </span>
                  </p>
                  <p className="mt-0.5 text-xs text-slate-400">{preset.description}</p>
                </div>
                {active && <CheckCircle2 className="h-5 w-5 shrink-0 text-volt" />}
              </button>
            );
          })}
        </div>

        <form onSubmit={handleCustomSubmit} className="mt-5 space-y-3 border-t border-white/10 pt-4">
          <p className="text-xs font-semibold text-slate-300">或输入自定义账号</p>
          <div className="grid grid-cols-2 gap-2.5">
            <input
              type="text"
              value={customId}
              onChange={(e) => setCustomId(e.target.value)}
              placeholder="User ID (如 u_web_99)"
              className="rounded-xl border border-white/10 bg-elevated px-3 py-2 text-xs text-white placeholder:text-slate-500 focus:border-volt focus:outline-none"
            />
            <input
              type="text"
              value={customNickname}
              onChange={(e) => setCustomNickname(e.target.value)}
              placeholder="用户昵称"
              className="rounded-xl border border-white/10 bg-elevated px-3 py-2 text-xs text-white placeholder:text-slate-500 focus:border-volt focus:outline-none"
            />
          </div>
          <button
            type="submit"
            className="w-full rounded-xl bg-volt py-2.5 text-sm font-bold text-black transition hover:brightness-105"
          >
            应用自定义账号并刷新
          </button>
        </form>
      </div>
    </div>
  );
}
