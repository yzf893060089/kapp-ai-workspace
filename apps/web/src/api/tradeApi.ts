import { httpClient, unwrapApiResponse } from './httpClient';
import type {
  ApiResponse,
  CatalogView,
  ChannelView,
  CheckoutRequest,
  CheckoutResult,
  MembershipView,
  OrderStatus,
  OrderView,
  PageResult,
  PaySyncResult,
  SubscriptionView,
} from '../types/trade';

export async function fetchCatalog(): Promise<CatalogView> {
  const { data } = await httpClient.get<ApiResponse<CatalogView>>('/api/capp/v1/plans');
  return unwrapApiResponse(data);
}

export async function fetchChannels(): Promise<ChannelView[]> {
  const { data } = await httpClient.get<ApiResponse<ChannelView[]>>('/api/capp/v1/channels');
  return unwrapApiResponse(data);
}

export async function fetchMembership(): Promise<MembershipView> {
  const { data } = await httpClient.get<ApiResponse<MembershipView>>('/api/capp/v1/membership');
  return unwrapApiResponse(data);
}

export async function fetchOrders(params?: {
  orderStatus?: OrderStatus;
  page?: number;
  pageSize?: number;
}): Promise<PageResult<OrderView>> {
  const { data } = await httpClient.get<ApiResponse<PageResult<OrderView>>>('/api/capp/v1/orders', {
    params: {
      page: params?.page ?? 1,
      pageSize: params?.pageSize ?? 30,
      ...(params?.orderStatus ? { orderStatus: params.orderStatus } : {}),
    },
  });
  return unwrapApiResponse(data);
}

export async function fetchOrderDetail(orderNo: string): Promise<OrderView> {
  const { data } = await httpClient.get<ApiResponse<OrderView>>(
    `/api/capp/v1/orders/${encodeURIComponent(orderNo)}`,
  );
  return unwrapApiResponse(data);
}

export async function createCheckoutOrder(payload: CheckoutRequest): Promise<CheckoutResult> {
  const { data } = await httpClient.post<ApiResponse<CheckoutResult>>('/api/capp/v1/orders', payload);
  return unwrapApiResponse(data);
}

export async function cancelOrder(orderNo: string): Promise<PaySyncResult> {
  const { data } = await httpClient.post<ApiResponse<PaySyncResult>>(
    `/api/capp/v1/orders/${encodeURIComponent(orderNo)}/cancel`,
  );
  return unwrapApiResponse(data);
}

export async function syncOrderStatus(orderNo: string): Promise<PaySyncResult> {
  const { data } = await httpClient.post<ApiResponse<PaySyncResult>>(
    `/api/capp/v1/orders/${encodeURIComponent(orderNo)}/sync-status`,
  );
  return unwrapApiResponse(data);
}

export async function cancelSubscription(
  subscriptionNo: string,
  reason = 'Web 端用户主动取消自动续费',
): Promise<SubscriptionView> {
  const { data } = await httpClient.post<ApiResponse<SubscriptionView>>(
    `/api/capp/v1/subscriptions/${encodeURIComponent(subscriptionNo)}/cancel`,
    { reason },
  );
  return unwrapApiResponse(data);
}

/**
 * Trigger sandbox payment confirmation webhook against `/api/capp/v1/webhooks/{channel}`
 * so users can complete end-to-end Web checkout and unlock VIP membership locally.
 */
export async function simulateSandboxWebhookPayment(
  order: OrderView,
  channelCheckoutPayload?: Record<string, unknown>,
): Promise<Record<string, unknown>> {
  const segment = order.channel === 'WECHAT_PAY' ? 'wechat' : 'alipay';
  const eventId = `WEB_SANDBOX_EVT_${order.orderNo}_${Date.now()}`;
  const agreementFromPayload =
    (channelCheckoutPayload?.externalAgreementNo as string | undefined) ||
    (channelCheckoutPayload?.contractCode as string | undefined);

  const body =
    order.channel === 'WECHAT_PAY'
      ? {
          eventId,
          eventType: 'PAYMENT_SUCCEEDED',
          out_trade_no: order.orderNo,
          transaction_id: `WX_WEB_TX_${order.orderNo}`,
          contractCode: agreementFromPayload ?? `WX_CTR_${order.orderNo}`,
        }
      : {
          eventId,
          eventType: 'PAYMENT_SUCCEEDED',
          out_trade_no: order.orderNo,
          trade_no: `ALI_WEB_TX_${order.orderNo}`,
          externalAgreementNo: agreementFromPayload ?? `ALI_AGR_${order.orderNo}`,
        };

  const { data } = await httpClient.post<ApiResponse<Record<string, unknown>>>(
    `/api/capp/v1/webhooks/${segment}`,
    body,
  );
  return unwrapApiResponse(data);
}
