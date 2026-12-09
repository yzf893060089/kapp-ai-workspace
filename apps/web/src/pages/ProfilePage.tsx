import {
  CheckCircle2,
  Crown,
  Flame,
  ReceiptText,
  RefreshCw,
  RotateCcw,
  UserRound,
} from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { AccountSwitcherModal } from '../components/common/AccountSwitcherModal';
import { CashierModal } from '../components/trade/CashierModal';
import { useMembershipQuery, useOrdersQuery, useTradeMutations } from '../hooks/useTradeQueries';
import { useSessionStore } from '../store/useSessionStore';
import { useWorkoutStore } from '../store/useWorkoutStore';
import {
  CHANNEL_LABEL,
  ORDER_STATUS_LABEL,
  SUBSCRIPTION_STATUS_LABEL,
  type OrderStatus,
  type OrderView,
} from '../types/trade';
import { formatDateTime } from '../utils/date';
import { formatCents } from '../utils/money';

type ProfileTab = 'ORDERS' | 'SUBSCRIPTIONS' | 'WORKOUTS';

export function ProfilePage() {
  const { userId, userNickname } = useSessionStore();
  const { completedLogs, resetDemoLogs } = useWorkoutStore();
  const membershipQuery = useMembershipQuery();
  const [tab, setTab] = useState<ProfileTab>('ORDERS');
  const [statusFilter, setStatusFilter] = useState<OrderStatus | 'ALL'>('ALL');
  const [showAccountModal, setShowAccountModal] = useState(false);
  const [resumeCashierOrder, setResumeCashierOrder] = useState<OrderView | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const ordersQuery = useOrdersQuery(statusFilter === 'ALL' ? undefined : statusFilter);
  const { cancelOrderMutation, syncOrderMutation, cancelSubscriptionMutation } =
    useTradeMutations();

  const membership = membershipQuery.data;
  const isVip = membership?.vip === true;
  const subscriptions = membership?.subscriptions ?? [];
  const orders = ordersQuery.data?.records ?? [];

  const handleCancelSubscription = async (subNo: string, planName: string) => {
    setFeedback(null);
    setErrorMsg(null);
    try {
      await cancelSubscriptionMutation.mutateAsync(subNo);
      setFeedback(`已取消「${planName}」自动续费，当前已购买周期的 VIP 权益继续保留。`);
    } catch (err) {
      setErrorMsg((err as Error).message || '取消自动续费失败');
    }
  };

  const handleCancelOrder = async (orderNo: string) => {
    setFeedback(null);
    setErrorMsg(null);
    try {
      const res = await cancelOrderMutation.mutateAsync(orderNo);
      setFeedback(res.message || `订单 ${orderNo} 已关闭`);
    } catch (err) {
      setErrorMsg((err as Error).message || '取消订单失败');
    }
  };

  const handleSyncOrder = async (orderNo: string) => {
    setFeedback(null);
    setErrorMsg(null);
    try {
      const res = await syncOrderMutation.mutateAsync(orderNo);
      setFeedback(res.message || `订单 ${orderNo} 最新状态：${ORDER_STATUS_LABEL[res.orderStatus]}`);
    } catch (err) {
      setErrorMsg((err as Error).message || '同步状态失败');
    }
  };

  return (
    <div className="space-y-6">
      {/* Header Profile Card */}
      <section className="flex flex-col justify-between gap-4 rounded-3xl border border-white/10 bg-surface p-6 sm:flex-row sm:items-center">
        <div className="flex items-center gap-4">
          <div
            className={`flex h-16 w-16 items-center justify-center rounded-2xl text-black ${
              isVip ? 'bg-vip-gold' : 'bg-volt'
            }`}
          >
            {isVip ? <Crown className="h-8 w-8" /> : <UserRound className="h-8 w-8" />}
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-xl font-black text-white">{userNickname}</h1>
              <span
                className={`rounded-full px-2.5 py-0.5 text-xs font-bold ${
                  isVip ? 'bg-vip-gold text-black' : 'bg-white/10 text-slate-300'
                }`}
              >
                {isVip ? `VIP · 剩余 ${membership?.remainingDays ?? 0} 天` : '普通会员'}
              </span>
            </div>
            <p className="mt-1 font-mono text-xs text-slate-400">
              X-User-Id: {userId} · X-Client-Platform: WEB
            </p>
          </div>
        </div>

        <div className="flex flex-wrap gap-2.5">
          <button
            type="button"
            onClick={() => setShowAccountModal(true)}
            className="rounded-xl border border-white/15 bg-elevated px-4 py-2.5 text-xs font-bold text-white hover:bg-white/10"
          >
            切换测试账号
          </button>
          <Link
            to="/membership"
            className="rounded-xl bg-vip-gold px-4 py-2.5 text-xs font-bold text-black hover:brightness-105"
          >
            {isVip ? '续费 / 升级 VIP' : '立即开通 VIP'}
          </Link>
        </div>
      </section>

      {feedback && (
        <div className="flex items-center gap-2 rounded-2xl border border-emerald-500/40 bg-emerald-500/10 px-4 py-3 text-xs text-emerald-300">
          <CheckCircle2 className="h-4 w-4 shrink-0" />
          {feedback}
        </div>
      )}
      {errorMsg && (
        <div className="rounded-2xl border border-rose-500/40 bg-rose-500/10 px-4 py-3 text-xs text-rose-300">
          {errorMsg}
        </div>
      )}

      {/* Section Tabs */}
      <div className="flex flex-wrap gap-2 border-b border-white/10 pb-3">
        <button
          type="button"
          onClick={() => setTab('ORDERS')}
          className={`inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold transition ${
            tab === 'ORDERS' ? 'bg-volt text-black' : 'bg-surface text-slate-300 hover:text-white'
          }`}
        >
          <ReceiptText className="h-4 w-4" />
          交易订单 ({orders.length})
        </button>
        <button
          type="button"
          onClick={() => setTab('SUBSCRIPTIONS')}
          className={`inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold transition ${
            tab === 'SUBSCRIPTIONS'
              ? 'bg-volt text-black'
              : 'bg-surface text-slate-300 hover:text-white'
          }`}
        >
          <Crown className="h-4 w-4" />
          连续包期订阅 ({subscriptions.length})
        </button>
        <button
          type="button"
          onClick={() => setTab('WORKOUTS')}
          className={`inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold transition ${
            tab === 'WORKOUTS' ? 'bg-volt text-black' : 'bg-surface text-slate-300 hover:text-white'
          }`}
        >
          <Flame className="h-4 w-4" />
          本地训练记录 ({completedLogs.length})
        </button>
      </div>

      {/* Tab Content */}
      {tab === 'ORDERS' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex flex-wrap gap-2">
              {(
                [
                  { key: 'ALL', label: '全部状态' },
                  { key: 'PAID', label: '已支付' },
                  { key: 'PENDING_PAY', label: '待支付' },
                  { key: 'CLOSED', label: '已关闭' },
                ] as const
              ).map((item) => (
                <button
                  key={item.key}
                  type="button"
                  onClick={() => setStatusFilter(item.key)}
                  className={`rounded-full px-3 py-1 text-xs font-semibold ${
                    statusFilter === item.key
                      ? 'bg-vip-gold text-black'
                      : 'border border-white/10 bg-surface text-slate-300'
                  }`}
                >
                  {item.label}
                </button>
              ))}
            </div>
            <button
              type="button"
              onClick={() => ordersQuery.refetch()}
              className="inline-flex items-center gap-1 text-xs font-semibold text-slate-400 hover:text-white"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${ordersQuery.isFetching ? 'animate-spin' : ''}`} />
              刷新订单
            </button>
          </div>

          {orders.length === 0 ? (
            <div className="rounded-2xl border border-white/10 bg-surface py-12 text-center text-sm text-slate-400">
              当前账号暂无{statusFilter === 'ALL' ? '' : ORDER_STATUS_LABEL[statusFilter]}订单。
            </div>
          ) : (
            <div className="space-y-3">
              {orders.map((order) => (
                <div
                  key={order.orderNo}
                  className="flex flex-col justify-between gap-4 rounded-2xl border border-white/10 bg-surface p-4 sm:flex-row sm:items-center"
                >
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-sm font-bold text-white">{order.planName}</span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          order.orderStatus === 'PAID'
                            ? 'bg-emerald-500/20 text-emerald-300'
                            : order.orderStatus === 'PENDING_PAY'
                              ? 'bg-amber-500/20 text-amber-300'
                              : 'bg-white/10 text-slate-400'
                        }`}
                      >
                        {ORDER_STATUS_LABEL[order.orderStatus]}
                      </span>
                    </div>
                    <p className="font-mono text-xs text-slate-400">
                      订单号：{order.orderNo} · 渠道：{CHANNEL_LABEL[order.channel]}
                    </p>
                    <p className="text-xs text-slate-500">
                      创建时间：{formatDateTime(order.createdAt)}
                      {order.paidAt ? ` · 支付时间：${formatDateTime(order.paidAt)}` : ''}
                    </p>
                  </div>

                  <div className="flex flex-col items-start gap-2 sm:items-end">
                    <span className="tabular-nums text-lg font-black text-white">
                      {formatCents(order.amountCents, order.currency)}
                    </span>
                    {order.orderStatus === 'PENDING_PAY' && (
                      <div className="flex flex-wrap gap-2">
                        <button
                          type="button"
                          onClick={() => setResumeCashierOrder(order)}
                          className="rounded-lg bg-volt px-3 py-1.5 text-xs font-bold text-black"
                        >
                          继续支付
                        </button>
                        <button
                          type="button"
                          onClick={() => handleSyncOrder(order.orderNo)}
                          className="rounded-lg border border-white/15 px-3 py-1.5 text-xs font-semibold text-slate-200"
                        >
                          同步状态
                        </button>
                        <button
                          type="button"
                          onClick={() => handleCancelOrder(order.orderNo)}
                          className="rounded-lg border border-rose-500/35 px-3 py-1.5 text-xs font-semibold text-rose-300"
                        >
                          取消订单
                        </button>
                      </div>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {tab === 'SUBSCRIPTIONS' && (
        <div className="space-y-3">
          {subscriptions.length === 0 ? (
            <div className="rounded-2xl border border-white/10 bg-surface py-12 text-center text-sm text-slate-400">
              当前账号暂无连续包期订阅记录。
            </div>
          ) : (
            subscriptions.map((sub) => (
              <div
                key={sub.subscriptionNo}
                className="flex flex-col justify-between gap-4 rounded-2xl border border-white/10 bg-surface p-5 sm:flex-row sm:items-center"
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="text-base font-bold text-white">{sub.planName}</span>
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                        sub.status === 'ACTIVE'
                          ? 'bg-emerald-500/20 text-emerald-300'
                          : 'bg-amber-500/20 text-amber-300'
                      }`}
                    >
                      {SUBSCRIPTION_STATUS_LABEL[sub.status]}
                    </span>
                  </div>
                  <p className="font-mono text-xs text-slate-400">
                    订阅号：{sub.subscriptionNo} · 渠道：{CHANNEL_LABEL[sub.channel]}
                  </p>
                  <p className="tabular-nums text-xs text-slate-300">
                    周期到期：{formatDateTime(sub.currentPeriodEnd)} · 下次续费价：
                    {formatCents(sub.renewPriceCents, sub.currency)}
                    {sub.nextBillingAt ? ` · 下次扣款：${formatDateTime(sub.nextBillingAt)}` : ''}
                  </p>
                </div>

                {sub.status === 'ACTIVE' && sub.autoRenewEnabled ? (
                  <button
                    type="button"
                    disabled={cancelSubscriptionMutation.isPending}
                    onClick={() => handleCancelSubscription(sub.subscriptionNo, sub.planName)}
                    className="rounded-xl border border-rose-500/40 bg-rose-500/10 px-4 py-2 text-xs font-bold text-rose-300 hover:bg-rose-500/20"
                  >
                    取消自动续费
                  </button>
                ) : (
                  <span className="text-xs text-slate-400">已关闭自动续费（续费 {sub.renewalCount} 次）</span>
                )}
              </div>
            ))
          )}
        </div>
      )}

      {tab === 'WORKOUTS' && (
        <div className="space-y-3">
          <div className="flex justify-end">
            <button
              type="button"
              onClick={resetDemoLogs}
              className="inline-flex items-center gap-1 text-xs font-semibold text-slate-400 hover:text-white"
            >
              <RotateCcw className="h-3.5 w-3.5" />
              重置示例打卡记录
            </button>
          </div>
          {completedLogs.map((log) => (
            <div
              key={log.id}
              className="flex items-center justify-between rounded-2xl border border-white/10 bg-surface p-4"
            >
              <div>
                <p className="text-sm font-bold text-white">{log.courseTitle}</p>
                <p className="mt-0.5 text-xs text-slate-400">
                  {log.category} · 完成时间 {formatDateTime(log.completedAt)}
                </p>
              </div>
              <div className="text-right">
                <p className="tabular-nums text-sm font-bold text-volt">{log.calories} kcal</p>
                <p className="tabular-nums text-xs text-slate-400">{log.durationMinutes} 分钟</p>
              </div>
            </div>
          ))}
        </div>
      )}

      {showAccountModal && <AccountSwitcherModal onClose={() => setShowAccountModal(false)} />}

      {resumeCashierOrder && (
        <CashierModal
          initialOrder={resumeCashierOrder}
          channelCheckoutPayload={{ sandbox: true }}
          onClose={() => setResumeCashierOrder(null)}
        />
      )}
    </div>
  );
}
