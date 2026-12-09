import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  cancelOrder,
  cancelSubscription,
  createCheckoutOrder,
  fetchCatalog,
  fetchMembership,
  fetchOrderDetail,
  fetchOrders,
  simulateSandboxWebhookPayment,
  syncOrderStatus,
} from '../api/tradeApi';
import { useSessionStore } from '../store/useSessionStore';
import type { CheckoutRequest, OrderStatus, OrderView } from '../types/trade';

export function useCatalogQuery() {
  const userId = useSessionStore((s) => s.userId);
  return useQuery({
    queryKey: ['catalog', userId],
    queryFn: fetchCatalog,
    staleTime: 30_000,
    retry: 1,
  });
}

export function useMembershipQuery() {
  const userId = useSessionStore((s) => s.userId);
  return useQuery({
    queryKey: ['membership', userId],
    queryFn: fetchMembership,
    staleTime: 15_000,
    retry: 1,
  });
}

export function useOrdersQuery(orderStatus?: OrderStatus) {
  const userId = useSessionStore((s) => s.userId);
  return useQuery({
    queryKey: ['orders', userId, orderStatus ?? 'ALL'],
    queryFn: () => fetchOrders({ orderStatus }),
    staleTime: 10_000,
    retry: 1,
  });
}

export function useOrderPollingQuery(orderNo: string | null, enabled: boolean) {
  const userId = useSessionStore((s) => s.userId);
  return useQuery({
    queryKey: ['orderDetail', userId, orderNo],
    queryFn: () => fetchOrderDetail(orderNo!),
    enabled: Boolean(orderNo) && enabled,
    refetchInterval: (query) => {
      const status = query.state.data?.orderStatus;
      return status === 'PENDING_PAY' ? 2500 : false;
    },
  });
}

export function useTradeMutations() {
  const queryClient = useQueryClient();

  const invalidateTradeState = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['membership'] }),
      queryClient.invalidateQueries({ queryKey: ['catalog'] }),
      queryClient.invalidateQueries({ queryKey: ['orders'] }),
      queryClient.invalidateQueries({ queryKey: ['orderDetail'] }),
    ]);
  };

  const checkoutMutation = useMutation({
    mutationFn: (payload: CheckoutRequest) => createCheckoutOrder(payload),
    onSuccess: invalidateTradeState,
  });

  const simulatePaymentMutation = useMutation({
    mutationFn: (args: { order: OrderView; payload?: Record<string, unknown> }) =>
      simulateSandboxWebhookPayment(args.order, args.payload),
    onSuccess: invalidateTradeState,
  });

  const syncOrderMutation = useMutation({
    mutationFn: (orderNo: string) => syncOrderStatus(orderNo),
    onSuccess: invalidateTradeState,
  });

  const cancelOrderMutation = useMutation({
    mutationFn: (orderNo: string) => cancelOrder(orderNo),
    onSuccess: invalidateTradeState,
  });

  const cancelSubscriptionMutation = useMutation({
    mutationFn: (subscriptionNo: string) => cancelSubscription(subscriptionNo),
    onSuccess: invalidateTradeState,
  });

  return {
    invalidateTradeState,
    checkoutMutation,
    simulatePaymentMutation,
    syncOrderMutation,
    cancelOrderMutation,
    cancelSubscriptionMutation,
  };
}
