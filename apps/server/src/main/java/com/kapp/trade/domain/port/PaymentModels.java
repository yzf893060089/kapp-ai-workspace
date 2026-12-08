package com.kapp.trade.domain.port;

import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.model.Money;

import java.util.Map;

/**
 * All Anti-Corruption Layer (ACL) command & result value objects for external payment gateways.
 */
public final class PaymentModels {

    private PaymentModels() {}

    public record PrepayCommand(
            String orderNo,
            String userId,
            String planCode,
            String planName,
            BillingMode billingMode,
            PaymentChannel channel,
            Money amount,
            String externalProductId,
            String externalBasePlanId,
            String externalOfferId,
            String returnUrl,
            String clientIp
    ) {}

    public record PrepayResult(
            boolean accepted,
            String channelPrepayId,
            String rawRequestJson,
            Map<String, Object> clientCheckoutPayload,
            String errorMessage
    ) {}

    public record QueryResult(
            boolean success,
            String remoteStatus,
            String channelTradeNo,
            String externalAgreementNo,
            String buyerId,
            String rawResponseJson,
            String errorMessage
    ) {
        public boolean isPaid() {
            return success && "PAID".equalsIgnoreCase(remoteStatus);
        }
    }

    public record AckResult(boolean success, String message) {}

    public record IapVerifyCommand(
            PaymentChannel channel,
            String orderNo,
            String userId,
            String productId,
            String transactionId,
            String originalTransactionId,
            String signedTransactionOrReceipt,
            String purchaseToken,
            String packageName
    ) {}

    public record IapVerifyResult(
            boolean verified,
            String channelTradeNo,
            String externalAgreementNo,
            String buyerId,
            String rawResponseJson,
            String errorMessage
    ) {}

    public record WebhookEvent(
            boolean verified,
            String eventId,
            String eventType,
            String orderNo,
            String subscriptionNo,
            String channelTradeNo,
            String externalAgreementNo,
            String buyerId,
            Long refundAmountCents,
            String errorMessage,
            Map<String, Object> rawParsed
    ) {}

    public record RefundCommand(
            String refundNo,
            String orderNo,
            String channelTradeNo,
            Money refundAmount,
            Money totalOrderAmount,
            String reason
    ) {}

    public record RefundResult(boolean success, String channelRefundNo, String errorMessage) {}
}
