import {
  AlertTriangle,
  Check,
  CheckCircle2,
  Crown,
  RefreshCw,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { CashierModal } from '../components/trade/CashierModal';
import { useCatalogQuery, useMembershipQuery, useTradeMutations } from '../hooks/useTradeQueries';
import { useSessionStore } from '../store/useSessionStore';
import {
  CHANNEL_LABEL,
  PERIOD_UNIT_LABEL,
  type BillingMode,
  type CheckoutResult,
  type PlanView,
  type WebPaymentChannel,
} from '../types/trade';
import { formatDateTime } from '../utils/date';
import { calcSavingsPercent, formatCents } from '../utils/money';

export function MembershipPage() {
  const userId = useSessionStore((s) => s.userId);
  const catalogQuery = useCatalogQuery();
  const membershipQuery = useMembershipQuery();
  const { checkoutMutation } = useTradeMutations();

  const [billingMode, setBillingMode] = useState<BillingMode>('AUTO_RENEW');
  const [selectedPlanCode, setSelectedPlanCode] = useState<string>('');
  const [selectedChannel, setSelectedChannel] = useState<WebPaymentChannel>('ALIPAY');
  const [checkoutError, setCheckoutError] = useState<string | null>(null);
  const [activeCashier, setActiveCashier] = useState<CheckoutResult | null>(null);

  const membership = membershipQuery.data;
  const catalog = catalogQuery.data;
  const isVip = membership?.vip === true;

  const filteredPlans = useMemo(() => {
    const list = catalog?.plans ?? [];
    return list
      .filter((plan) => plan.billingMode === billingMode)
      .sort((a, b) => a.durationDays - b.durationDays);
  }, [catalog?.plans, billingMode]);

  useEffect(() => {
    if (filteredPlans.length === 0) return;
    if (!filteredPlans.some((p) => p.planCode === selectedPlanCode)) {
      setSelectedPlanCode(filteredPlans[0].planCode);
    }
  }, [filteredPlans, selectedPlanCode]);

  const selectedPlan: PlanView | undefined =
    filteredPlans.find((p) => p.planCode === selectedPlanCode) ?? filteredPlans[0];

  const webChannels = useMemo(() => {
    const serverChannels = catalog?.channels ?? [];
    const allowed = serverChannels.filter(
      (c): c is typeof c & { channel: WebPaymentChannel } =>
        c.channel === 'ALIPAY' || c.channel === 'WECHAT_PAY',
    );
    if (allowed.length > 0) return allowed;
    return [
      { channel: 'ALIPAY' as const, displayName: '支付宝', supportsAutoRenew: true, sandboxMode: true },
      { channel: 'WECHAT_PAY' as const, displayName: '微信支付', supportsAutoRenew: true, sandboxMode: true },
    ];
  }, [catalog?.channels]);

  useEffect(() => {
    if (!webChannels.some((c) => c.channel === selectedChannel) && webChannels[0]) {
      setSelectedChannel(webChannels[0].channel);
    }
  }, [webChannels, selectedChannel]);

  const handleCheckout = async () => {
    if (!selectedPlan) return;
    setCheckoutError(null);
    const idempotencyKey =
      typeof crypto !== 'undefined' && crypto.randomUUID
        ? crypto.randomUUID()
        : `web-${Date.now()}-${Math.random().toString(16).slice(2)}`;

    try {
      const result = await checkoutMutation.mutateAsync({
        planCode: selectedPlan.planCode,
        channel: selectedChannel,
        idempotencyKey,
        returnUrl: window.location.href,
        remark: 'Web C-end Fitness Purchase',
      });
      setActiveCashier(result);
    } catch (err) {
      setCheckoutError((err as Error).message || '创建订单失败，请稍后重试');
    }
  };

  return (
    <div className="space-y-8">
      {/* VIP Status Header */}
      <section className="rounded-3xl border border-vip-gold/40 bg-gradient-to-br from-vip-gold/15 via-surface to-obsidian p-6 sm:p-8">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 rounded-full bg-vip-gold/20 px-3 py-1 text-xs font-bold text-vip-gold">
              <Crown className="h-3.5 w-3.5" />
              {isVip ? 'KappFit VIP 会员生效中' : '升级 KappFit PRO 会员'}
            </div>
            <h1 className="text-2xl font-black text-white sm:text-3xl">
              {isVip && membership
                ? `尊享会员剩余 ${membership.remainingDays} 天`
                : '解锁全站专业训练课程与周期计划'}
            </h1>
            <p className="text-sm text-slate-300">
              {isVip && membership
                ? `当前账号 ${membership.userId} · 有效期至 ${formatDateTime(membership.effectiveEndAt)} · 累计获赠 ${membership.totalDaysGranted} 天`
                : `当前账号 ${userId} · 支持连续包期首期特惠与普通单次卡，通过支付宝或微信支付即时到账。`}
            </p>
          </div>

          <Link
            to="/profile"
            className="inline-flex shrink-0 items-center justify-center rounded-xl border border-white/15 bg-white/5 px-4 py-2.5 text-xs font-semibold text-white hover:bg-white/10"
          >
            查看我的订单与订阅 →
          </Link>
        </div>
      </section>

      {/* Error State if backend offline */}
      {catalogQuery.isError && (
        <div className="flex flex-col justify-between gap-4 rounded-2xl border border-rose-500/40 bg-rose-500/10 p-4 sm:flex-row sm:items-center">
          <div className="flex items-start gap-3">
            <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-rose-400" />
            <div>
              <p className="text-sm font-bold text-white">无法加载会员套餐目录</p>
              <p className="text-xs text-rose-200">
                {(catalogQuery.error as Error)?.message || '请确认本地交易后端 apps/server 已启动。'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => catalogQuery.refetch()}
            className="inline-flex shrink-0 items-center gap-1.5 rounded-xl bg-white/10 px-4 py-2 text-xs font-bold text-white hover:bg-white/20"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            重新连接
          </button>
        </div>
      )}

      {/* Main Purchase Layout */}
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          {/* Billing Mode Switcher */}
          <div className="flex items-center justify-between gap-4">
            <h2 className="text-lg font-bold text-white">1. 选择会员方案</h2>
            <div className="inline-flex rounded-xl border border-white/10 bg-surface p-1">
              <button
                type="button"
                onClick={() => setBillingMode('AUTO_RENEW')}
                className={`rounded-lg px-3.5 py-1.5 text-xs font-bold transition ${
                  billingMode === 'AUTO_RENEW'
                    ? 'bg-vip-gold text-black'
                    : 'text-slate-300 hover:text-white'
                }`}
              >
                连续包期（首期特惠）
              </button>
              <button
                type="button"
                onClick={() => setBillingMode('ONE_TIME')}
                className={`rounded-lg px-3.5 py-1.5 text-xs font-bold transition ${
                  billingMode === 'ONE_TIME'
                    ? 'bg-vip-gold text-black'
                    : 'text-slate-300 hover:text-white'
                }`}
              >
                普通单次购买
              </button>
            </div>
          </div>

          {/* Plans Grid */}
          {catalogQuery.isLoading ? (
            <div className="grid gap-4 sm:grid-cols-3">
              {[1, 2, 3].map((n) => (
                <div
                  key={n}
                  className="h-44 animate-pulse rounded-2xl border border-white/10 bg-surface"
                />
              ))}
            </div>
          ) : (
            <div className="grid gap-4 sm:grid-cols-3">
              {filteredPlans.map((plan) => {
                const selected = selectedPlan?.planCode === plan.planCode;
                const savings = calcSavingsPercent(plan.listPriceCents, plan.displayPriceCents);
                return (
                  <button
                    key={plan.planCode}
                    type="button"
                    onClick={() => setSelectedPlanCode(plan.planCode)}
                    className={`relative flex flex-col justify-between rounded-2xl border p-5 text-left transition ${
                      selected
                        ? 'border-vip-gold bg-elevated shadow-lg shadow-vip-gold/10'
                        : 'border-white/10 bg-surface hover:border-white/25'
                    }`}
                  >
                    {plan.eligibleForIntroPrice ? (
                      <span className="absolute -top-2.5 right-4 rounded-full bg-vip-gold px-2.5 py-0.5 text-[11px] font-extrabold text-black">
                        首期特惠 · 省 {savings}%
                      </span>
                    ) : savings > 0 ? (
                      <span className="absolute -top-2.5 right-4 rounded-full bg-volt px-2.5 py-0.5 text-[11px] font-extrabold text-black">
                        限时省 {savings}%
                      </span>
                    ) : null}

                    <div>
                      <p className="text-sm font-bold text-white">{plan.planName}</p>
                      <p className="mt-1 text-xs text-slate-400">
                        有效期 {plan.durationDays} 天
                      </p>
                    </div>

                    <div className="mt-5">
                      <div className="flex items-baseline gap-2">
                        <span
                          className={`tabular-nums text-2xl font-black ${
                            selected ? 'text-vip-gold' : 'text-white'
                          }`}
                        >
                          {formatCents(plan.displayPriceCents, plan.currency)}
                        </span>
                        {plan.listPriceCents > plan.displayPriceCents && (
                          <span className="tabular-nums text-xs text-slate-500 line-through">
                            {formatCents(plan.listPriceCents, plan.currency)}
                          </span>
                        )}
                      </div>

                      {plan.billingMode === 'AUTO_RENEW' && plan.renewPriceCents !== null ? (
                        <p className="tabular-nums mt-1 text-[11px] text-slate-400">
                          到期续费 {formatCents(plan.renewPriceCents, plan.currency)}/
                          {PERIOD_UNIT_LABEL[plan.periodType]}，随时可取消
                        </p>
                      ) : (
                        <p className="mt-1 text-[11px] text-slate-400">一次性买断，到期不续费</p>
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          )}

          {/* Web Payment Channel Selector */}
          <div className="space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-bold text-white">2. 选择 Web 支付方式</h2>
              <span className="text-xs text-slate-400">
                服务端 PlatformChannelPolicy (WEB) 仅开放以下渠道
              </span>
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              {webChannels.map((channel) => {
                const isSelected = selectedChannel === channel.channel;
                const isAlipay = channel.channel === 'ALIPAY';
                return (
                  <button
                    key={channel.channel}
                    type="button"
                    onClick={() => setSelectedChannel(channel.channel)}
                    className={`flex items-center justify-between rounded-2xl border p-4 text-left transition ${
                      isSelected
                        ? 'border-volt bg-volt/10'
                        : 'border-white/10 bg-surface hover:border-white/25'
                    }`}
                  >
                    <div className="flex items-center gap-3">
                      <span
                        className={`inline-flex h-10 w-10 items-center justify-center rounded-xl text-sm font-black text-white ${
                          isAlipay ? 'bg-sky-500' : 'bg-emerald-500'
                        }`}
                      >
                        {isAlipay ? '支' : '微'}
                      </span>
                      <div>
                        <p className="text-sm font-bold text-white">
                          {CHANNEL_LABEL[channel.channel]}
                        </p>
                        <p className="text-xs text-slate-400">
                          {channel.supportsAutoRenew ? '支持单次与连续包期签约' : '仅支持单次付款'}
                          {channel.sandboxMode ? ' · 沙盒联调模式' : ''}
                        </p>
                      </div>
                    </div>

                    {isSelected && <CheckCircle2 className="h-5 w-5 text-volt" />}
                  </button>
                );
              })}
            </div>
          </div>
        </div>

        {/* Summary & Checkout Card */}
        <aside className="h-fit space-y-5 rounded-3xl border border-white/15 bg-surface p-6 lg:sticky lg:top-24">
          <div>
            <h3 className="flex items-center gap-2 text-base font-bold text-white">
              <Sparkles className="h-4 w-4 text-vip-gold" />
              VIP 尊享会员权益
            </h3>
            <ul className="mt-3 space-y-2 text-xs text-slate-300">
              <li className="flex items-center gap-2">
                <Check className="h-4 w-4 shrink-0 text-volt" />
                解锁全站高阶 HIIT、哑铃塑形、脊柱修复 VIP 课程
              </li>
              <li className="flex items-center gap-2">
                <Check className="h-4 w-4 shrink-0 text-volt" />
                解锁 4 周力量雕刻等付费周期训练营
              </li>
              <li className="flex items-center gap-2">
                <Check className="h-4 w-4 shrink-0 text-volt" />
                支持 Web / iOS 跨端实时同步同一账号 VIP 权益
              </li>
            </ul>
          </div>

          <div className="space-y-2 border-t border-white/10 pt-4 text-xs">
            <div className="flex justify-between text-slate-400">
              <span>已选方案</span>
              <span className="font-semibold text-white">
                {selectedPlan?.planName ?? '请选择会员卡'}
              </span>
            </div>
            <div className="flex justify-between text-slate-400">
              <span>支付方式</span>
              <span className="font-semibold text-white">{CHANNEL_LABEL[selectedChannel]}</span>
            </div>
            <div className="flex items-baseline justify-between pt-2">
              <span className="text-sm font-bold text-white">实付金额</span>
              <span className="tabular-nums text-2xl font-black text-vip-gold">
                {selectedPlan
                  ? formatCents(selectedPlan.displayPriceCents, selectedPlan.currency)
                  : '—'}
              </span>
            </div>
          </div>

          {checkoutError && (
            <div className="rounded-xl border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-300">
              {checkoutError}
            </div>
          )}

          <button
            type="button"
            disabled={!selectedPlan || checkoutMutation.isPending}
            onClick={handleCheckout}
            className="flex w-full items-center justify-center gap-2 rounded-xl bg-vip-gold py-3.5 text-sm font-black text-black transition hover:brightness-105 disabled:opacity-45"
          >
            <ShieldCheck className="h-4 w-4" />
            {checkoutMutation.isPending
              ? '正在创建交易订单...'
              : selectedPlan
                ? `${CHANNEL_LABEL[selectedChannel]} 立即开通 · ${formatCents(selectedPlan.displayPriceCents, selectedPlan.currency)}`
                : '请先选择方案'}
          </button>

          <p className="text-[11px] leading-relaxed text-slate-500">
            点击立即开通将调用 <code className="text-slate-400">POST /api/capp/v1/orders</code>{' '}
            生成幂等订单并弹出 Web 扫码收银台，沙盒模式下可直接模拟支付成功 Webhook 完成开通。
          </p>
        </aside>
      </div>

      {activeCashier && (
        <CashierModal
          initialOrder={activeCashier.order}
          channelCheckoutPayload={activeCashier.channelCheckoutPayload}
          onClose={() => setActiveCashier(null)}
        />
      )}
    </div>
  );
}
