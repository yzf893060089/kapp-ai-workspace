package com.kapp.trade.domain.service;

import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.model.MembershipSku;
import com.kapp.trade.domain.model.Money;

public class OrderPricingService {

    private final IntroOfferPolicy introOfferPolicy = new IntroOfferPolicy();

    public record PricingDecision(
            Money payableAmount,
            boolean introOfferApplied,
            String externalProductId,
            String externalBasePlanId,
            String externalOfferId
    ) {}

    public PricingDecision price(MembershipSku sku, PaymentChannel channel, boolean hasUsedIntroOfferForPeriod) {
        sku.requirePurchasable(channel);
        Money payable = introOfferPolicy.resolveEffectivePrice(sku, channel, hasUsedIntroOfferForPeriod);
        boolean introApplied = introOfferPolicy.isEligibleForIntroOffer(sku, hasUsedIntroOfferForPeriod);
        var mapping = sku.findEnabledMapping(channel);
        return new PricingDecision(
                payable,
                introApplied,
                mapping.map(MembershipSku.ChannelSkuMapping::externalProductId).orElse(sku.getPlanCode()),
                mapping.map(MembershipSku.ChannelSkuMapping::externalBasePlanId).orElse(null),
                introApplied ? mapping.map(MembershipSku.ChannelSkuMapping::externalOfferId).orElse(null) : null
        );
    }
}
