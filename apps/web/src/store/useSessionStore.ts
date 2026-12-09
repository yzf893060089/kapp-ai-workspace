import { create } from 'zustand';
import { persist } from 'zustand/middleware';

export interface DemoAccountPreset {
  userId: string;
  nickname: string;
  description: string;
}

export const DEMO_ACCOUNT_PRESETS: DemoAccountPreset[] = [
  {
    userId: 'u_web_fit_01',
    nickname: '健身探索者',
    description: '全新 C 端体验账号 · 连续包期享首期特惠价',
  },
  {
    userId: 'u_1001',
    nickname: '支付宝老会员',
    description: '后端预置数据账号 · 包含既有支付宝包月订阅',
  },
  {
    userId: 'u_1003',
    nickname: '年卡 VIP 会员',
    description: '后端预置数据账号 · 享全站 VIP 专属课程权益',
  },
];

interface SessionState {
  userId: string;
  userNickname: string;
  switchUser: (userId: string, nickname?: string) => void;
}

export const useSessionStore = create<SessionState>()(
  persist(
    (set) => ({
      userId: DEMO_ACCOUNT_PRESETS[0].userId,
      userNickname: DEMO_ACCOUNT_PRESETS[0].nickname,
      switchUser: (userId, nickname) => {
        const cleanId = userId.trim();
        if (!cleanId) return;
        const cleanNick = nickname?.trim() || cleanId;
        set({ userId: cleanId, userNickname: cleanNick });
      },
    }),
    {
      name: 'kapp-web-session-v1',
    },
  ),
);
