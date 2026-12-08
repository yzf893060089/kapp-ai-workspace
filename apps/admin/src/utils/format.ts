import type { CSSProperties } from 'react';
import dayjs from 'dayjs';

export function formatYuan(cents?: number | null): string {
  if (cents === null || cents === undefined) return '—';
  return `¥${(cents / 100).toFixed(2)}`;
}

export function formatDateTime(val?: string | null): string {
  if (!val) return '—';
  return dayjs(val).format('YYYY-MM-DD HH:mm:ss');
}

export interface ChannelMeta {
  label: string;
  color: string;
  hex: string;
  bg: string;
  border: string;
}

export const CHANNEL_META: Record<string, ChannelMeta> = {
  ALIPAY: {
    label: '支付宝',
    color: 'blue',
    hex: '#1677ff',
    bg: '#eff6ff',
    border: '#bfdbfe',
  },
  WECHAT_PAY: {
    label: '微信支付',
    color: 'green',
    hex: '#07c160',
    bg: '#ecfdf5',
    border: '#a7f3d0',
  },
  APPLE_IAP: {
    label: 'Apple IAP',
    color: 'default',
    hex: '#18181b',
    bg: '#f4f4f5',
    border: '#d4d4d8',
  },
  GOOGLE_PLAY: {
    label: 'Google Play',
    color: 'orange',
    hex: '#ea580c',
    bg: '#fff7ed',
    border: '#fed7aa',
  },
};

export function getChannelTagStyle(channel: string): CSSProperties {
  const meta = CHANNEL_META[channel];
  if (!meta) return {};
  return {
    color: meta.hex,
    backgroundColor: meta.bg,
    borderColor: meta.border,
  };
}

export const BILLING_MODE_META: Record<string, { label: string; color: string }> = {
  ONE_TIME: { label: '普通单次卡', color: 'default' },
  AUTO_RENEW: { label: '连续包期卡', color: 'gold' },
};

export const PERIOD_TYPE_LABEL: Record<string, string> = {
  MONTHLY: '月卡',
  QUARTERLY: '季卡',
  YEARLY: '年卡',
};

export const ORDER_STATUS_META: Record<string, { label: string; color: string }> = {
  PENDING_PAY: { label: '待支付', color: 'processing' },
  PAID: { label: '已支付', color: 'success' },
  CLOSED: { label: '已关闭', color: 'default' },
  REFUNDED: { label: '已全额退款', color: 'error' },
  PARTIAL_REFUNDED: { label: '部分退款', color: 'warning' },
  FAILED: { label: '失败', color: 'error' },
};

export const SUB_STATUS_META: Record<string, { label: string; color: string }> = {
  ACTIVE: { label: '生效中', color: 'success' },
  GRACE_PERIOD: { label: '宽限期', color: 'warning' },
  CANCELLED: { label: '已取消续费', color: 'default' },
  EXPIRED: { label: '已过期', color: 'default' },
  REVOKED: { label: '已退款回收', color: 'error' },
};

export const ENTITLEMENT_STATUS_META: Record<string, { label: string; color: string }> = {
  ACTIVE: { label: '生效中', color: 'success' },
  EXPIRED: { label: '已过期', color: 'default' },
  REVOKED: { label: '已回收', color: 'error' },
};

export const PLAN_STATUS_META: Record<string, { label: string; color: string }> = {
  DRAFT: { label: '草稿', color: 'default' },
  ON_SALE: { label: '在售', color: 'success' },
  OFF_SALE: { label: '已下架', color: 'warning' },
};
