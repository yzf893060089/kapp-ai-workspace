package com.kapp.trade.domain;

import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.EntitlementStatus;
import com.kapp.trade.domain.enums.OrderStatus;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.enums.PlanStatus;
import com.kapp.trade.domain.enums.SubscriptionStatus;
import com.kapp.trade.domain.model.MembershipSku;
import com.kapp.trade.domain.model.Money;
import com.kapp.trade.domain.model.SubscriptionAggregate;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.domain.model.TradeOrderAggregate;
import com.kapp.trade.domain.model.UserEntitlementAggregate;
import com.kapp.trade.domain.service.IntroOfferPolicy;
import com.kapp.trade.domain.service.OrderPricingService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pure Java unit tests verifying DDD Value Objects, Policies, and Aggregate Invariants without Spring.
 */
class TradeDomainUnitTest {

    private MembershipSku autoMonthSku() {
        return new MembershipSku(
                4L, "VIP_MONTH_AUTO", "连续包月卡", "首期15元，次期19元",
                BillingMode.AUTO_RENEW, PeriodType.MONTHLY, 30,
                Money.cny(3000), Money.cny(1500), Money.cny(1900),
                PlanStatus.ON_SALE, 40,
                List.of(new MembershipSku.ChannelSkuMapping(
                        PaymentChannel.ALIPAY, "VIP_MONTH_AUTO", "ALI_AGR", "INTRO_15", Money.cny(1500), true
                ))
        );
    }

    @Test
    void moneyValueObjectEnforcesCurrencyAndArithmetic() {
        Money a = Money.cny(1500);
        Money b = Money.cny(400);
        assertThat(a.add(b)).isEqualTo(Money.cny(1900));
        assertThat(a.subtract(b)).isEqualTo(Money.cny(1100));
        assertThat(a.toYuanString()).isEqualTo("15.00");

        Money usd = Money.ofCents(100, "USD");
        assertThatThrownBy(() -> a.add(usd))
                .isInstanceOf(TradeException.class)
                .hasMessageContaining("跨币种");
    }

    @Test
    void introOfferPolicyShouldChargeRenewPriceAfterFirstUsage() {
        MembershipSku sku = autoMonthSku();
        IntroOfferPolicy policy = new IntroOfferPolicy();
        OrderPricingService pricing = new OrderPricingService();

        assertThat(policy.isEligibleForIntroOffer(sku, false)).isTrue();
        var firstPurchase = pricing.price(sku, PaymentChannel.ALIPAY, false);
        assertThat(firstPurchase.introOfferApplied()).isTrue();
        assertThat(firstPurchase.payableAmount()).isEqualTo(Money.cny(1500));

        assertThat(policy.isEligibleForIntroOffer(sku, true)).isFalse();
        var repeatPurchase = pricing.price(sku, PaymentChannel.ALIPAY, true);
        assertThat(repeatPurchase.introOfferApplied()).isFalse();
        assertThat(repeatPurchase.payableAmount()).isEqualTo(Money.cny(1900));
    }

    @Test
    void orderAggregateGuardsOwnershipAndStateTransitions() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 22, 0);
        TradeOrderAggregate order = TradeOrderAggregate.createInitialPurchase(
                "ORD_UNIT_01", "u_alice", "Alice", autoMonthSku(), PaymentChannel.ALIPAY,
                Money.cny(1500), "idem_unit_01", null, 30, now
        );
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING_PAY);
        assertThat(order.pullDomainEvents()).hasSize(1);

        assertThatThrownBy(() -> order.cancelByUser("u_bob", now.plusMinutes(1)))
                .isInstanceOf(TradeException.class)
                .extracting("code").isEqualTo("FORBIDDEN");

        assertThat(order.closeIfExpired(now.plusMinutes(10))).isFalse();
        assertThat(order.closeIfExpired(now.plusMinutes(31))).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CLOSED);

        assertThatThrownBy(() -> order.markPaid("TRD_01", null, now.plusMinutes(32)))
                .isInstanceOf(TradeException.class)
                .extracting("code").isEqualTo("INVALID_ORDER_STATUS");
    }

    @Test
    void entitlementAndSubscriptionAggregatesStackDaysAndCancelCleanly() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 22, 0);
        UserEntitlementAggregate ent = UserEntitlementAggregate.createEmpty("u_alice", now);
        ent.grantDays(30, "ORD_1", now);
        assertThat(ent.isEffectiveVip(now.plusDays(5))).isTrue();
        assertThat(ent.getEffectiveEndAt()).isEqualTo(now.plusDays(30));

        ent.grantDays(90, "ORD_2", now.plusDays(5));
        assertThat(ent.getEffectiveEndAt()).isEqualTo(now.plusDays(120));
        assertThat(ent.getTotalDaysGranted()).isEqualTo(120);

        ent.revokeDays(120, "ORD_2", now.plusDays(5));
        assertThat(ent.getStatus()).isEqualTo(EntitlementStatus.REVOKED);

        SubscriptionAggregate sub = SubscriptionAggregate.activateNew(
                "SUB_UNIT_01", "u_alice", 4L, "VIP_MONTH_AUTO", "连续包月卡",
                PeriodType.MONTHLY, PaymentChannel.ALIPAY, "AGR_01", Money.cny(1900), 30, now
        );
        sub.renew(30, now.plusDays(29));
        assertThat(sub.getRenewalCount()).isEqualTo(1);
        assertThat(sub.getCurrentPeriodEnd()).isEqualTo(now.plusDays(60));

        sub.cancelAutoRenewByUser("u_alice", "不想续费了", now.plusDays(31));
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
        assertThat(sub.isAutoRenewEnabled()).isFalse();
        assertThat(sub.getCurrentPeriodEnd()).isEqualTo(now.plusDays(60));
    }
}
