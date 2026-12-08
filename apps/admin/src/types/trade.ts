export type BillingMode = 'ONE_TIME' | 'AUTO_RENEW';
export type PeriodType = 'MONTHLY' | 'QUARTERLY' | 'YEARLY';
export type PlanStatus = 'DRAFT' | 'ON_SALE' | 'OFF_SALE';
export type PaymentChannel = 'ALIPAY' | 'WECHAT_PAY' | 'APPLE_IAP' | 'GOOGLE_PLAY';
export type OrderType = 'INITIAL_PURCHASE' | 'AUTO_RENEWAL';
export type OrderStatus = 'PENDING_PAY' | 'PAID' | 'CLOSED' | 'REFUNDED' | 'PARTIAL_REFUNDED' | 'FAILED';
export type SubscriptionStatus = 'ACTIVE' | 'GRACE_PERIOD' | 'CANCELLED' | 'EXPIRED' | 'REVOKED';
export type EntitlementStatus = 'ACTIVE' | 'EXPIRED' | 'REVOKED';
export type RefundStatus = 'PENDING' | 'SUCCESS' | 'FAILED';

export interface PageResult<T> {
  records: T[];
  total: number;
  page: number;
  pageSize: number;
}

export interface MembershipPlan {
  id: number;
  planCode: string;
  planName: string;
  description?: string;
  billingMode: BillingMode;
  periodType: PeriodType;
  durationDays: number;
  listPriceCents: number;
  salePriceCents: number;
  renewPriceCents?: number | null;
  currency: string;
  status: PlanStatus;
  sortOrder: number;
  createdAt: string;
  updatedAt: string;
}

export interface PlanChannelMapping {
  id?: number;
  planId?: number;
  channel: PaymentChannel;
  externalProductId: string;
  externalBasePlanId?: string | null;
  externalOfferId?: string | null;
  channelPriceCents: number;
  currency: string;
  enabled: number;
}

export interface PlanWithMappings {
  plan: MembershipPlan;
  channelMappings: PlanChannelMapping[];
}

export interface TradeOrder {
  id: number;
  orderNo: string;
  userId: string;
  userNickname?: string;
  planId: number;
  planCode: string;
  planName: string;
  billingMode: BillingMode;
  periodType: PeriodType;
  durationDays: number;
  orderType: OrderType;
  subscriptionId?: number | null;
  channel: PaymentChannel;
  amountCents: number;
  currency: string;
  orderStatus: OrderStatus;
  channelTradeNo?: string | null;
  idempotencyKey: string;
  paidAt?: string | null;
  expireAt: string;
  closedAt?: string | null;
  remark?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface PaymentTransaction {
  id: number;
  txNo: string;
  orderNo: string;
  channel: PaymentChannel;
  txType: string;
  amountCents: number;
  currency: string;
  txStatus: string;
  channelTradeNo?: string | null;
  channelBuyerId?: string | null;
  rawRequest?: string | null;
  rawResponse?: string | null;
  failReason?: string | null;
  completedAt?: string | null;
  createdAt: string;
}

export interface Subscription {
  id: number;
  subscriptionNo: string;
  userId: string;
  planId: number;
  planCode: string;
  planName: string;
  periodType: PeriodType;
  channel: PaymentChannel;
  externalAgreementNo?: string | null;
  status: SubscriptionStatus;
  autoRenewEnabled: number;
  currentPeriodStart: string;
  currentPeriodEnd: string;
  nextBillingAt?: string | null;
  renewPriceCents: number;
  currency: string;
  renewalCount: number;
  cancelReason?: string | null;
  cancelledAt?: string | null;
  createdAt: string;
}

export interface UserEntitlement {
  id: number;
  userId: string;
  vipLevel: string;
  status: EntitlementStatus;
  effectiveStartAt: string;
  effectiveEndAt: string;
  totalDaysGranted: number;
  lastOrderNo?: string | null;
  updatedAt: string;
}

export interface RefundOrder {
  id: number;
  refundNo: string;
  orderNo: string;
  channel: PaymentChannel;
  refundAmountCents: number;
  currency: string;
  refundStatus: RefundStatus;
  reason: string;
  operator: string;
  revokeEntitlement: number;
  channelRefundNo?: string | null;
  failReason?: string | null;
  refundedAt?: string | null;
  createdAt: string;
}

export interface ChannelConfig {
  id: number;
  channel: PaymentChannel;
  displayName: string;
  enabled: number;
  sandboxMode: number;
  supportsAutoRenew: number;
  appId: string;
  merchantOrBundleId: string;
  notifyUrl: string;
  extraConfigJson?: string | null;
  updatedBy: string;
  updatedAt: string;
}

export interface ChannelWebhookLog {
  id: number;
  eventId: string;
  channel: PaymentChannel;
  eventType: string;
  orderNo?: string | null;
  subscriptionNo?: string | null;
  verifyStatus: string;
  processStatus: string;
  payload: string;
  errorMessage?: string | null;
  receivedAt: string;
  processedAt?: string | null;
}

export interface OrderDetailResponse {
  order: TradeOrder;
  transactions: PaymentTransaction[];
  subscription?: Subscription | null;
  refunds: RefundOrder[];
}

export interface DashboardOverview {
  summary: {
    totalGmvCents: number;
    totalOrders: number;
    paidOrders: number;
    activeSubscriptions: number;
    activeVipUsers: number;
    totalRefundCents: number;
  };
  channelBreakdown: Array<{
    channel: PaymentChannel;
    orderCount: number;
    paidCount: number;
    amountCents: number;
  }>;
  planBreakdown: Array<{
    planCode: string;
    planName: string;
    billingMode: BillingMode;
    orderCount: number;
    paidCount: number;
    amountCents: number;
  }>;
  recentOrders: TradeOrder[];
}
