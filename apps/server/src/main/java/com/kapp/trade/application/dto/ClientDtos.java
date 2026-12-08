package com.kapp.trade.application.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * C-end client commands, read views, and runtime checkout DTOs.
 */
public final class ClientDtos {

    private ClientDtos() {}

    public record CheckoutCommand(
            String userId,
            String userNickname,
            String clientPlatform,
            @NotBlank(message = "planCode 不能为空") String planCode,
            @NotBlank(message = "channel 不能为空") String channel,
            @NotBlank(message = "idempotencyKey 不能为空") String idempotencyKey,
            String returnUrl,
            String remark
    ) {}

    public record VerifyAppleCommand(
            @NotBlank(message = "orderNo 不能为空") String orderNo,
            String productId,
            String transactionId,
            String originalTransactionId,
            String signedTransactionInfo
    ) {}

    public record VerifyGoogleCommand(
            @NotBlank(message = "orderNo 不能为空") String orderNo,
            String productId,
            String purchaseToken,
            String googleOrderId,
            String packageName
    ) {}

    public record RestoreIapCommand(
            @NotBlank(message = "channel 不能为空") String channel,
            String externalAgreementOrToken
    ) {}

    public record ChannelOptionView(
            String channel,
            String displayName,
            String externalProductId,
            String externalBasePlanId,
            String externalOfferId,
            long payablePriceCents,
            String currency,
            boolean supportsAutoRenew
    ) {}

    public record PlanView(
            String planCode,
            String planName,
            String description,
            String billingMode,
            String periodType,
            int durationDays,
            long listPriceCents,
            long displayPriceCents,
            Long renewPriceCents,
            String currency,
            boolean eligibleForIntroPrice,
            List<ChannelOptionView> availableChannels
    ) {}

    public record ChannelView(
            String channel,
            String displayName,
            boolean supportsAutoRenew,
            boolean sandboxMode
    ) {}

    public record CatalogView(
            String clientPlatform,
            String userId,
            List<PlanView> plans,
            List<ChannelView> channels
    ) {}

    public record SubscriptionView(
            String subscriptionNo,
            String planCode,
            String planName,
            String periodType,
            String channel,
            String status,
            boolean autoRenewEnabled,
            LocalDateTime currentPeriodStart,
            LocalDateTime currentPeriodEnd,
            LocalDateTime nextBillingAt,
            long renewPriceCents,
            String currency,
            int renewalCount
    ) {}

    public record MembershipView(
            String userId,
            boolean vip,
            String vipLevel,
            String entitlementStatus,
            LocalDateTime effectiveStartAt,
            LocalDateTime effectiveEndAt,
            long remainingDays,
            int totalDaysGranted,
            List<SubscriptionView> subscriptions
    ) {}

    public record OrderView(
            String orderNo,
            String planCode,
            String planName,
            String billingMode,
            String periodType,
            int durationDays,
            String orderType,
            String channel,
            long amountCents,
            String currency,
            String orderStatus,
            String channelTradeNo,
            LocalDateTime paidAt,
            LocalDateTime expireAt,
            LocalDateTime closedAt,
            LocalDateTime createdAt
    ) {}

    public record CheckoutResult(
            OrderView order,
            boolean introOfferApplied,
            boolean deduplicated,
            Map<String, Object> channelCheckoutPayload
    ) {}

    public record PaySyncResult(
            String orderNo,
            String orderStatus,
            String remoteChannelStatus,
            boolean syncedToPaid,
            String message
    ) {}

    public record RestoreResult(
            boolean restored,
            int restoredSubscriptionCount,
            MembershipView membership,
            String message
    ) {}

    public record LegacyCreateOrderRequest(
            @NotBlank(message = "userId 不能为空") String userId,
            String userNickname,
            @NotBlank(message = "planCode 不能为空") String planCode,
            @NotBlank(message = "channel 不能为空") String channel,
            @NotBlank(message = "idempotencyKey 不能为空") String idempotencyKey,
            String returnUrl,
            String remark
    ) {}

    public record LegacyAppleVerifyRequest(
            @NotBlank(message = "orderNo 不能为空") String orderNo,
            @NotBlank(message = "userId 不能为空") String userId,
            String productId,
            String transactionId,
            String originalTransactionId,
            String signedTransactionInfo
    ) {}

    public record LegacyGoogleVerifyRequest(
            @NotBlank(message = "orderNo 不能为空") String orderNo,
            @NotBlank(message = "userId 不能为空") String userId,
            String productId,
            String purchaseToken,
            String googleOrderId,
            String packageName
    ) {}
}
