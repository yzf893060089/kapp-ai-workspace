import http from './client';
import type {
  ChannelConfig,
  ChannelWebhookLog,
  DashboardOverview,
  MembershipPlan,
  OrderDetailResponse,
  PageResult,
  PlanChannelMapping,
  PlanWithMappings,
  RefundOrder,
  Subscription,
  TradeOrder,
  UserEntitlement,
} from '../types/trade';

export const tradeApi = {
  getDashboardOverview: () =>
    http.get<never, DashboardOverview>('/admin/v1/dashboard/overview'),

  listPlans: (params?: Record<string, unknown>) =>
    http.get<never, PageResult<PlanWithMappings>>('/admin/v1/plans', { params }),

  createPlan: (data: Record<string, unknown>) =>
    http.post<never, MembershipPlan>('/admin/v1/plans', data),

  updatePlan: (id: number, data: Record<string, unknown>) =>
    http.put<never, MembershipPlan>(`/admin/v1/plans/${id}`, data),

  updatePlanStatus: (id: number, status: string) =>
    http.patch<never, MembershipPlan>(`/admin/v1/plans/${id}/status`, { status }),

  getPlanMappings: (id: number) =>
    http.get<never, PlanChannelMapping[]>(`/admin/v1/plans/${id}/channel-mappings`),

  savePlanMappings: (id: number, mappings: PlanChannelMapping[]) =>
    http.put<never, PlanChannelMapping[]>(`/admin/v1/plans/${id}/channel-mappings`, { mappings }),

  listOrders: (params?: Record<string, unknown>) =>
    http.get<never, PageResult<TradeOrder>>('/admin/v1/orders', { params }),

  getOrderDetail: (orderNo: string) =>
    http.get<never, OrderDetailResponse>(`/admin/v1/orders/${orderNo}`),

  closeOrder: (orderNo: string) =>
    http.post<never, TradeOrder>(`/admin/v1/orders/${orderNo}/close`),

  sandboxCreateOrder: (data: Record<string, unknown>) =>
    http.post<never, { order: TradeOrder; channelPayParams: Record<string, unknown> }>(
      '/admin/v1/orders/sandbox-create',
      data,
    ),

  listSubscriptions: (params?: Record<string, unknown>) =>
    http.get<never, PageResult<Subscription>>('/admin/v1/subscriptions', { params }),

  simulateRenewal: (subscriptionNo: string) =>
    http.post<never, Subscription>(`/admin/v1/subscriptions/${subscriptionNo}/simulate-renewal`),

  cancelSubscription: (subscriptionNo: string, reason: string) =>
    http.post<never, Subscription>(`/admin/v1/subscriptions/${subscriptionNo}/cancel`, { reason }),

  listEntitlements: (params?: Record<string, unknown>) =>
    http.get<never, PageResult<UserEntitlement>>('/admin/v1/entitlements', { params }),

  listRefunds: (params?: Record<string, unknown>) =>
    http.get<never, PageResult<RefundOrder>>('/admin/v1/refunds', { params }),

  createRefund: (data: Record<string, unknown>) =>
    http.post<never, RefundOrder>('/admin/v1/refunds', data),

  listChannels: () =>
    http.get<never, ChannelConfig[]>('/admin/v1/channels'),

  updateChannel: (channel: string, data: Record<string, unknown>) =>
    http.put<never, ChannelConfig>(`/admin/v1/channels/${channel}`, data),

  listWebhooks: (params?: Record<string, unknown>) =>
    http.get<never, PageResult<ChannelWebhookLog>>('/admin/v1/webhooks', { params }),

  replayWebhook: (id: number) =>
    http.post<never, Record<string, unknown>>(`/admin/v1/webhooks/${id}/replay`),
};
