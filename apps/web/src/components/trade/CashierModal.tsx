import { CheckCircle2, Clock, Crown, RefreshCw, ShieldCheck, Smartphone, X } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { useOrderPollingQuery, useTradeMutations } from '../../hooks/useTradeQueries';
import { CHANNEL_LABEL, ORDER_STATUS_LABEL, type OrderView } from '../../types/trade';
import { formatCountdownSeconds, remainingSecondsUntil } from '../../utils/date';
import { formatCents } from '../../utils/money';

interface CashierModalProps {
  initialOrder: OrderView;
  channelCheckoutPayload?: Record<string, unknown>;
  onClose: () => void;
  onPaidSuccess?: (order: OrderView) => void;
}

/**
 * Generates a deterministic 15x15 QR-like SVG matrix from an order identifier
 * so the Web Cashier displays a scannable-style payment matrix offline.
 */
function buildDeterministicMatrix(seed: string): boolean[][] {
  const size = 15;
  const grid: boolean[][] = Array.from({ length: size }, () => Array(size).fill(false));

  const drawFinder = (r0: number, c0: number) => {
    for (let r = 0; r < 5; r++) {
      for (let c = 0; c < 5; c++) {
        const border = r === 0 || r === 4 || c === 0 || c === 4;
        const center = r === 2 && c === 2;
        grid[r0 + r][c0 + c] = border || center;
      }
    }
  };

  drawFinder(0, 0);
  drawFinder(0, size - 5);
  drawFinder(size - 5, 0);

  let hash = 2166136261;
  for (let i = 0; i < seed.length; i++) {
    hash ^= seed.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }

  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      const inFinder =
        (r < 6 && c < 6) || (r < 6 && c >= size - 6) || (r >= size - 6 && c < 6);
      if (inFinder) continue;
      hash ^= (r * 31 + c * 17) & 0xff;
      hash = Math.imul(hash, 16777619);
      grid[r][c] = (hash & 1) === 1;
    }
  }
  return grid;
}

export function CashierModal({
  initialOrder,
  channelCheckoutPayload,
  onClose,
  onPaidSuccess,
}: CashierModalProps) {
  const { simulatePaymentMutation, syncOrderMutation, cancelOrderMutation } = useTradeMutations();
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionNotice, setActionNotice] = useState<string | null>(null);
  const [expireSeconds, setExpireSeconds] = useState(() =>
    remainingSecondsUntil(initialOrder.expireAt),
  );

  const pollingQuery = useOrderPollingQuery(initialOrder.orderNo, true);
  const currentOrder = pollingQuery.data ?? initialOrder;
  const isPaid = currentOrder.orderStatus === 'PAID';
  const isPending = currentOrder.orderStatus === 'PENDING_PAY';
  const isSandbox = channelCheckoutPayload?.sandbox !== false;

  const qrMatrix = useMemo(
    () => buildDeterministicMatrix(`${currentOrder.channel}:${currentOrder.orderNo}`),
    [currentOrder.channel, currentOrder.orderNo],
  );

  useEffect(() => {
    if (!isPending) return;
    const timer = window.setInterval(() => {
      setExpireSeconds(remainingSecondsUntil(currentOrder.expireAt));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [isPending, currentOrder.expireAt]);

  useEffect(() => {
    if (isPaid) {
      onPaidSuccess?.(currentOrder);
    }
  }, [isPaid, currentOrder, onPaidSuccess]);

  const handleSimulateSandboxPay = async () => {
    setActionError(null);
    setActionNotice(null);
    try {
      await simulatePaymentMutation.mutateAsync({
        order: currentOrder,
        payload: channelCheckoutPayload,
      });
      await pollingQuery.refetch();
      setActionNotice('沙盒支付回调已送达后端，VIP 会员权益已实时发放！');
    } catch (err) {
      setActionError((err as Error).message || '模拟支付失败');
    }
  };

  const handleManualSync = async () => {
    setActionError(null);
    setActionNotice(null);
    try {
      const res = await syncOrderMutation.mutateAsync(currentOrder.orderNo);
      await pollingQuery.refetch();
      setActionNotice(res.message || `当前状态：${ORDER_STATUS_LABEL[res.orderStatus]}`);
    } catch (err) {
      setActionError((err as Error).message || '同步订单状态失败');
    }
  };

  const handleCancelOrder = async () => {
    setActionError(null);
    setActionNotice(null);
    try {
      await cancelOrderMutation.mutateAsync(currentOrder.orderNo);
      await pollingQuery.refetch();
      setActionNotice('订单已取消');
    } catch (err) {
      setActionError((err as Error).message || '取消订单失败');
    }
  };

  const isAlipay = currentOrder.channel === 'ALIPAY';

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md rounded-3xl border border-white/15 bg-surface p-6 shadow-2xl">
        <div className="flex items-center justify-between border-b border-white/10 pb-4">
          <div className="flex items-center gap-2.5">
            <span
              className={`inline-flex h-8 w-8 items-center justify-center rounded-xl text-xs font-extrabold text-white ${
                isAlipay ? 'bg-sky-500' : 'bg-emerald-500'
              }`}
            >
              {isAlipay ? '支' : '微'}
            </span>
            <div>
              <h3 className="text-base font-bold text-white">
                {CHANNEL_LABEL[currentOrder.channel]} · Web 收银台
              </h3>
              <p className="font-mono text-[11px] text-slate-400">
                订单号 {currentOrder.orderNo}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭收银台"
            className="rounded-full bg-white/5 p-1.5 text-slate-400 hover:text-white"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {isPaid ? (
          <div className="my-6 flex flex-col items-center text-center">
            <div className="flex h-16 w-16 items-center justify-center rounded-full bg-emerald-500/20 text-emerald-400">
              <CheckCircle2 className="h-10 w-10" />
            </div>
            <h4 className="mt-4 text-xl font-extrabold text-white">支付成功 · VIP 已开通</h4>
            <p className="mt-1 text-sm text-slate-300">
              您已成功购买「{currentOrder.planName}」（
              <span className="tabular-nums font-bold text-vip-gold">
                {formatCents(currentOrder.amountCents, currentOrder.currency)}
              </span>
              ），全站专业训练课程已立即解锁。
            </p>
            {currentOrder.channelTradeNo && (
              <p className="mt-2 font-mono text-xs text-slate-400">
                渠道流水号：{currentOrder.channelTradeNo}
              </p>
            )}
            <button
              type="button"
              onClick={onClose}
              className="mt-6 flex w-full items-center justify-center gap-2 rounded-xl bg-vip-gold py-3 text-sm font-bold text-black transition hover:brightness-105"
            >
              <Crown className="h-4 w-4" />
              立即前往畅练 VIP 课程
            </button>
          </div>
        ) : (
          <div className="mt-5 flex flex-col items-center">
            <p className="text-xs text-slate-400">{currentOrder.planName}</p>
            <p className="tabular-nums mt-1 text-3xl font-black text-white">
              {formatCents(currentOrder.amountCents, currentOrder.currency)}
            </p>

            {isPending ? (
              <div className="mt-2 inline-flex items-center gap-1.5 rounded-full bg-amber-500/15 px-3 py-1 text-xs font-medium text-amber-300">
                <Clock className="h-3.5 w-3.5" />
                请在{' '}
                <span className="tabular-nums font-bold">
                  {formatCountdownSeconds(expireSeconds)}
                </span>{' '}
                内完成扫码支付（自动轮询状态中）
              </div>
            ) : (
              <div className="mt-2 rounded-full bg-white/10 px-3 py-1 text-xs font-semibold text-slate-300">
                当前状态：{ORDER_STATUS_LABEL[currentOrder.orderStatus]}
              </div>
            )}

            <div className="mt-5 rounded-2xl bg-white p-3.5 shadow-inner">
              <svg
                width="165"
                height="165"
                viewBox="0 0 15 15"
                aria-label="支付二维码"
                className="block"
              >
                {qrMatrix.map((row, r) =>
                  row.map(
                    (filled, c) =>
                      filled && (
                        <rect
                          key={`${r}-${c}`}
                          x={c}
                          y={r}
                          width="1"
                          height="1"
                          fill={isAlipay ? '#0284c7' : '#059669'}
                        />
                      ),
                  ),
                )}
              </svg>
            </div>

            <p className="mt-3 inline-flex items-center gap-1.5 text-xs text-slate-400">
              <Smartphone className="h-3.5 w-3.5" />
              请使用手机 {CHANNEL_LABEL[currentOrder.channel]} 扫一扫完成付款
            </p>

            {actionNotice && (
              <div className="mt-3 w-full rounded-xl border border-emerald-500/40 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-300">
                {actionNotice}
              </div>
            )}
            {actionError && (
              <div className="mt-3 w-full rounded-xl border border-rose-500/40 bg-rose-500/10 px-3 py-2 text-xs text-rose-300">
                {actionError}
              </div>
            )}

            {isPending && (
              <div className="mt-5 w-full space-y-2.5">
                {isSandbox && (
                  <button
                    type="button"
                    onClick={handleSimulateSandboxPay}
                    disabled={simulatePaymentMutation.isPending}
                    className="flex w-full items-center justify-center gap-2 rounded-xl bg-volt py-3 text-sm font-bold text-black transition hover:brightness-105 disabled:opacity-50"
                  >
                    <ShieldCheck className="h-4 w-4" />
                    {simulatePaymentMutation.isPending
                      ? '正在模拟银行与 Webhook 回调...'
                      : '沙盒环境：模拟扫码支付成功'}
                  </button>
                )}

                <div className="grid grid-cols-2 gap-2.5">
                  <button
                    type="button"
                    onClick={handleManualSync}
                    disabled={syncOrderMutation.isPending}
                    className="flex items-center justify-center gap-1.5 rounded-xl border border-white/10 bg-elevated py-2.5 text-xs font-semibold text-slate-200 hover:bg-white/10"
                  >
                    <RefreshCw
                      className={`h-3.5 w-3.5 ${syncOrderMutation.isPending ? 'animate-spin' : ''}`}
                    />
                    已支付，刷新状态
                  </button>
                  <button
                    type="button"
                    onClick={handleCancelOrder}
                    disabled={cancelOrderMutation.isPending}
                    className="rounded-xl border border-rose-500/30 bg-rose-500/10 py-2.5 text-xs font-semibold text-rose-300 hover:bg-rose-500/20"
                  >
                    取消待支付订单
                  </button>
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
