package com.kapp.trade.application.dto;

import com.kapp.trade.infrastructure.persistence.po.MembershipPlanPO;
import com.kapp.trade.infrastructure.persistence.po.PaymentTransactionPO;
import com.kapp.trade.infrastructure.persistence.po.PlanChannelMappingPO;
import com.kapp.trade.infrastructure.persistence.po.RefundOrderPO;
import com.kapp.trade.infrastructure.persistence.po.SubscriptionPO;
import com.kapp.trade.infrastructure.persistence.po.TradeOrderPO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

/**
 * B-side Admin console request and response DTOs.
 */
public final class AdminDtos {

    private AdminDtos() {}

    public record PlanUpsertRequest(
            @NotBlank(message = "planCode 不能为空") String planCode,
            @NotBlank(message = "planName 不能为空") String planName,
            String description,
            @NotBlank(message = "billingMode 不能为空") String billingMode,
            @NotBlank(message = "periodType 不能为空") String periodType,
            @NotNull(message = "durationDays 不能为空") @Min(1) Integer durationDays,
            @NotNull(message = "listPriceCents 不能为空") @Min(1) Long listPriceCents,
            @NotNull(message = "salePriceCents 不能为空") @Min(1) Long salePriceCents,
            Long renewPriceCents,
            String currency,
            Integer sortOrder
    ) {}

    public record PlanStatusRequest(@NotBlank(message = "status 不能为空") String status) {}

    public record ChannelMappingItem(
            @NotBlank(message = "channel 不能为空") String channel,
            @NotBlank(message = "externalProductId 不能为空") String externalProductId,
            String externalBasePlanId,
            String externalOfferId,
            @NotNull(message = "channelPriceCents 不能为空") Long channelPriceCents,
            String currency,
            @NotNull(message = "enabled 不能为空") Integer enabled
    ) {}

    public record ChannelMappingBatchRequest(
            @NotEmpty(message = "mappings 不能为空") @Valid List<ChannelMappingItem> mappings
    ) {}

    public record PlanWithMappings(
            MembershipPlanPO plan,
            List<PlanChannelMappingPO> channelMappings
    ) {}

    public record OrderDetailView(
            TradeOrderPO order,
            List<PaymentTransactionPO> transactions,
            SubscriptionPO subscription,
            List<RefundOrderPO> refunds
    ) {}

    public record SandboxOrderRequest(
            @NotBlank(message = "userId 不能为空") String userId,
            String userNickname,
            @NotBlank(message = "planCode 不能为空") String planCode,
            @NotBlank(message = "channel 不能为空") String channel,
            boolean autoPay,
            String remark
    ) {}

    public record AdminCreateOrderResponse(
            TradeOrderPO order,
            Map<String, Object> channelPayParams,
            boolean deduplicated
    ) {}

    public record RefundCreateRequest(
            @NotBlank(message = "orderNo 不能为空") String orderNo,
            @NotNull(message = "refundAmountCents 不能为空") @Min(1) Long refundAmountCents,
            @NotBlank(message = "reason 不能为空") String reason,
            String operator,
            boolean revokeEntitlement
    ) {}

    public record CancelSubscriptionRequest(String reason) {}

    public record ChannelConfigUpdateRequest(
            @NotBlank(message = "displayName 不能为空") String displayName,
            @NotNull Integer enabled,
            @NotNull Integer sandboxMode,
            @NotNull Integer supportsAutoRenew,
            @NotBlank(message = "appId 不能为空") String appId,
            @NotBlank(message = "merchantOrBundleId 不能为空") String merchantOrBundleId,
            @NotBlank(message = "notifyUrl 不能为空") String notifyUrl,
            String extraConfigJson,
            String updatedBy
    ) {}
}
