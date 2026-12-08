package com.kapp.trade.domain.model;

import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.enums.PlanStatus;

import java.util.List;
import java.util.Optional;

public class MembershipSku {

    public record ChannelSkuMapping(
            PaymentChannel channel,
            String externalProductId,
            String externalBasePlanId,
            String externalOfferId,
            Money channelPrice,
            boolean enabled
    ) {}

    private final Long planId;
    private final String planCode;
    private final String planName;
    private final String description;
    private final BillingMode billingMode;
    private final PeriodType periodType;
    private final int durationDays;
    private final Money listPrice;
    private final Money salePrice;
    private final Money renewPrice;
    private final PlanStatus status;
    private final int sortOrder;
    private final List<ChannelSkuMapping> channelMappings;

    public MembershipSku(Long planId, String planCode, String planName, String description,
                         BillingMode billingMode, PeriodType periodType, int durationDays,
                         Money listPrice, Money salePrice, Money renewPrice,
                         PlanStatus status, int sortOrder, List<ChannelSkuMapping> channelMappings) {
        this.planId = planId;
        this.planCode = planCode;
        this.planName = planName;
        this.description = description;
        this.billingMode = billingMode;
        this.periodType = periodType;
        this.durationDays = durationDays;
        this.listPrice = listPrice;
        this.salePrice = salePrice;
        this.renewPrice = renewPrice;
        this.status = status;
        this.sortOrder = sortOrder;
        this.channelMappings = channelMappings != null ? List.copyOf(channelMappings) : List.of();
    }

    public boolean isOnSale() { return status == PlanStatus.ON_SALE; }
    public boolean isAutoRenew() { return billingMode == BillingMode.AUTO_RENEW; }

    public Optional<ChannelSkuMapping> findEnabledMapping(PaymentChannel channel) {
        return channelMappings.stream().filter(m -> m.channel() == channel && m.enabled()).findFirst();
    }

    public Money resolveBasePrice(PaymentChannel channel) {
        return findEnabledMapping(channel).map(ChannelSkuMapping::channelPrice).orElse(salePrice);
    }

    public void requirePurchasable(PaymentChannel channel) {
        if (!isOnSale()) {
            throw TradeException.badRequest("PLAN_NOT_ON_SALE", "当前会员卡已下架或未开售: " + planName);
        }
        Optional<ChannelSkuMapping> mapping = channelMappings.stream().filter(m -> m.channel() == channel).findFirst();
        if (mapping.isPresent() && !mapping.get().enabled()) {
            throw TradeException.badRequest("CHANNEL_SKU_DISABLED", "该会员卡在当前支付渠道暂不可用");
        }
    }

    public Long getPlanId() { return planId; }
    public String getPlanCode() { return planCode; }
    public String getPlanName() { return planName; }
    public String getDescription() { return description; }
    public BillingMode getBillingMode() { return billingMode; }
    public PeriodType getPeriodType() { return periodType; }
    public int getDurationDays() { return durationDays; }
    public Money getListPrice() { return listPrice; }
    public Money getSalePrice() { return salePrice; }
    public Money getRenewPrice() { return renewPrice; }
    public PlanStatus getStatus() { return status; }
    public int getSortOrder() { return sortOrder; }
    public List<ChannelSkuMapping> getChannelMappings() { return channelMappings; }
}
