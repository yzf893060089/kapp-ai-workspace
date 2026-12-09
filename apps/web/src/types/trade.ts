export type BillingMode = 'ONE_TIME' | 'AUTO_RENEW';
export type PeriodType = 'MONTHLY' | 'QUARTERLY' | 'YEARLY';
export type PaymentChannel = 'ALIPAY' | 'WECHAT_PAY' | 'APPLE_IAP' | 'GOOGLE_PLAY';
export type WebPaymentChannel = 'ALIPAY' | 'WECHAT_PAY';
export type OrderType = 'INITIAL_PURCHASE' | 'AUTO_RENEWAL';
export type OrderStatus =
  | 'PENDING_PAY'
  | 'PAID'
  | 'CLOSED'
  | 'REFUNDED'
  | 'PARTIAL_REFUNDED'
  | 'FAILED';
export type SubscriptionStatus = 'ACTIVE' | 'GRACE_PERIOD' | 'CANCELLED' | 'EXPIRED' | 'REVOKED';
export type EntitlementStatus = 'ACTIVE' | 'EXPIRED' | 'REVOKED';

export interface ApiResponse<T> {
  code: string;
  message: string;
  data: T | null;
  timestamp?: string;
}

export interface PageResult<T> {
  records: T[];
  total: number;
  page: number;
  pageSize: number;
}

export interface ChannelOptionView {
  channel: PaymentChannel;
  displayName: string;
  externalProductId: string;
  externalBasePlanId: string | null;
  externalOfferId: string | null;
  payablePriceCents: number;
  currency: string;
  supportsAutoRenew: boolean;
}

export interface PlanView {
  planCode: string;
  planName: string;
  description: string | null;
  billingMode: BillingMode;
  periodType: PeriodType;
  durationDays: number;
  listPriceCents: number;
  displayPriceCents: number;
  renewPriceCents: number | null;
  currency: string;
  eligibleForIntroPrice: boolean;
  availableChannels: ChannelOptionView[];
}

export interface ChannelView {
  channel: PaymentChannel;
  displayName: string;
  supportsAutoRenew: boolean;
  sandboxMode: boolean;
}

export interface CatalogView {
  clientPlatform: string;
  userId: string | null;
  plans: PlanView[];
  channels: ChannelView[];
}

export interface SubscriptionView {
  subscriptionNo: string;
  planCode: string;
  planName: string;
  periodType: PeriodType;
  channel: PaymentChannel;
  status: SubscriptionStatus;
  autoRenewEnabled: boolean;
  currentPeriodStart: string;
  currentPeriodEnd: string;
  nextBillingAt: string | null;
  renewPriceCents: number;
  currency: string;
  renewalCount: number;
}

export interface MembershipView {
  userId: string;
  vip: boolean;
  vipLevel: string | null;
  entitlementStatus: EntitlementStatus | null;
  effectiveStartAt: string | null;
  effectiveEndAt: string | null;
  remainingDays: number;
  totalDaysGranted: number;
  subscriptions: SubscriptionView[];
}

export interface OrderView {
  orderNo: string;
  planCode: string;
  planName: string;
  billingMode: BillingMode;
  periodType: PeriodType;
  durationDays: number;
  orderType: OrderType;
  channel: PaymentChannel;
  amountCents: number;
  currency: string;
  orderStatus: OrderStatus;
  channelTradeNo: string | null;
  paidAt: string | null;
  expireAt: string;
  closedAt: string | null;
  createdAt: string;
}

export interface CheckoutRequest {
  planCode: string;
  channel: WebPaymentChannel;
  idempotencyKey: string;
  returnUrl?: string;
  remark?: string;
}

export interface CheckoutResult {
  order: OrderView;
  introOfferApplied: boolean;
  deduplicated: boolean;
  channelCheckoutPayload: Record<string, unknown>;
}

export interface PaySyncResult {
  orderNo: string;
  orderStatus: OrderStatus;
  remoteChannelStatus: string | null;
  syncedToPaid: boolean;
  message: string | null;
}

export const ORDER_STATUS_LABEL: Record<OrderStatus, string> = {
  PENDING_PAY: '待支付',
  PAID: '已支付',
  CLOSED: '已关闭',
  REFUNDED: '已退款',
  PARTIAL_REFUNDED: '部分退款',
  FAILED: '支付失败',
};

export const SUBSCRIPTION_STATUS_LABEL: Record<SubscriptionStatus, string> = {
  ACTIVE: '生效中',
  GRACE_PERIOD: '宽限期',
  CANCELLED: '已取消自动续费',
  EXPIRED: '已过期',
  REVOKED: '已撤销',
};

export const CHANNEL_LABEL: Record<PaymentChannel, string> = {
  ALIPAY: '支付宝',
  WECHAT_PAY: '微信支付',
  APPLE_IAP: 'Apple 内购',
  GOOGLE_PLAY: 'Google Play',
};

export const PERIOD_UNIT_LABEL: Record<PeriodType, string> = {
  MONTHLY: '月',
  QUARTERLY: '季',
  YEARLY: '年',
};
