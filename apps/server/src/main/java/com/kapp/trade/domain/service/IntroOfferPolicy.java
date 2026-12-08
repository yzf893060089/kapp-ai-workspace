package com.kapp.trade.domain.service;

import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.model.MembershipSku;
import com.kapp.trade.domain.model.Money;

/**
 * Prevents repeated abuse of AUTO_RENEW introductory pricing per user & period.
 */
public class IntroOfferPolicy {

    public boolean isEligibleForIntroOffer(MembershipSku sku, boolean hasUsedIntroOfferForPeriod) {
        return sku.isAutoRenew() && !hasUsedIntroOfferForPeriod;
    }

    public Money resolveEffectivePrice(MembershipSku sku, PaymentChannel channel, boolean hasUsedIntroOfferForPeriod) {
        Money basePrice = sku.resolveBasePrice(channel);
        if (!sku.isAutoRenew()) {
            return basePrice;
        }
        if (hasUsedIntroOfferForPeriod && sku.getRenewPrice() != null && sku.getRenewPrice().isPositive()) {
            return sku.getRenewPrice();
        }
        return basePrice;
    }
}
