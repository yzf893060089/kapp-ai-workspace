package com.kapp.trade.infrastructure.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kapp.trade.common.IdGenerator;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.port.PaymentModels.*;
import com.kapp.trade.infrastructure.persistence.mapper.ChannelConfigMapper;
import com.kapp.trade.infrastructure.persistence.po.ChannelConfigPO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Google Play Billing / RTDN ACL client (empty/stub implementation).
 */
@Component
public class GooglePlayPaymentClient extends AbstractStubPaymentClient {

    private static final Logger log = LoggerFactory.getLogger(GooglePlayPaymentClient.class);

    public GooglePlayPaymentClient(ObjectMapper objectMapper, ChannelConfigMapper channelConfigMapper) {
        super(objectMapper, channelConfigMapper);
    }

    @Override
    public PaymentChannel channel() {
        return PaymentChannel.GOOGLE_PLAY;
    }

    @Override
    public PrepayResult prepay(PrepayCommand cmd) {
        ChannelConfigPO cfg = loadConfig(PaymentChannel.GOOGLE_PLAY);
        log.info("[ACL-STUB][GOOGLE_PLAY] prepare BillingFlowParams orderNo={}, productId={}, basePlanId={}",
                cmd.orderNo(), cmd.externalProductId(), cmd.externalBasePlanId());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("integrationMode", INTEGRATION_MODE_STUB);
        payload.put("channel", PaymentChannel.GOOGLE_PLAY.name());
        payload.put("packageName", cfg.getAppId());
        payload.put("productId", cmd.externalProductId());
        payload.put("basePlanId", cmd.externalBasePlanId());
        payload.put("offerId", cmd.externalOfferId());
        payload.put("obfuscatedExternalAccountId", cmd.orderNo());
        payload.put("orderNo", cmd.orderNo());
        payload.put("amountCents", cmd.amount().cents());
        payload.put("sandbox", isSandbox(cfg));
        return new PrepayResult(true, cmd.orderNo(), toJson(payload), payload, null);
    }

    @Override
    public QueryResult queryOrder(String orderNo, String channelTradeNo) {
        // TODO [Google Play Developer API v3]: purchases.subscriptionsv2.get / purchases.products.get
        log.info("[ACL-STUB][GOOGLE_PLAY] queryOrder orderNo={}", orderNo);
        return new QueryResult(true, "PENDING_GP_BILLING", channelTradeNo,
                null, null, "{\"stub\":true,\"note\":\"Awaiting Google Play purchaseToken verification\"}", null);
    }

    @Override
    public AckResult closeOrder(String orderNo) {
        return new AckResult(true, "Google Play local pending order closed: " + orderNo);
    }

    @Override
    public IapVerifyResult verifyIapReceipt(IapVerifyCommand cmd) {
        // TODO [Google Play Developer API v3]: verify purchaseToken & call acknowledge()
        ChannelConfigPO cfg = loadConfig(PaymentChannel.GOOGLE_PLAY);
        if (!isSandbox(cfg) && (cmd.purchaseToken() == null || cmd.purchaseToken().isBlank())) {
            return new IapVerifyResult(false, null, null, null, "{}", "Missing Google Play purchaseToken");
        }
        String purchaseToken = (cmd.purchaseToken() != null && !cmd.purchaseToken().isBlank())
                ? cmd.purchaseToken() : "GP_TOKEN_STUB_" + cmd.orderNo();
        String gpOrderId = (cmd.transactionId() != null && !cmd.transactionId().isBlank())
                ? cmd.transactionId() : "GPA.STUB." + cmd.orderNo();
        Map<String, Object> resp = Map.of(
                "integrationMode", INTEGRATION_MODE_STUB,
                "acknowledgementState", 1,
                "orderId", gpOrderId,
                "purchaseToken", purchaseToken
        );
        return new IapVerifyResult(true, gpOrderId, purchaseToken, "gp_" + cmd.userId(), toJson(resp), null);
    }

    @Override
    public WebhookEvent parseWebhook(String rawPayload, Map<String, String> headers) {
        // TODO [Google Pub/Sub RTDN]: verify Google OIDC Bearer token & base64 decode message.data
        ChannelConfigPO cfg = loadConfig(PaymentChannel.GOOGLE_PLAY);
        Map<String, Object> map = parseJsonMap(rawPayload);
        String authHeader = headers != null ? headers.get("authorization") : null;
        if (!isSandbox(cfg) && (authHeader == null || !authHeader.startsWith("Bearer "))) {
            return new WebhookEvent(false, null, "UNKNOWN", null, null, null, null, null, null,
                    "Missing Google Cloud Pub/Sub OIDC Bearer token in non-sandbox mode", map);
        }

        String eventId = firstNonBlank(map, "eventId", "messageId");
        if (eventId == null) {
            eventId = IdGenerator.nextId("GP_EVT_");
        }
        String eventType = normalizeType(firstNonBlank(map, "eventType", "notificationType"));
        String orderNo = firstNonBlank(map, "orderNo", "obfuscatedExternalAccountId");
        String token = firstNonBlank(map, "purchaseToken", "agreementNo");
        String gpOrderId = firstNonBlank(map, "channelTradeNo", "googleOrderId");
        if (gpOrderId == null && orderNo != null) {
            gpOrderId = "GPA." + orderNo;
        }
        return new WebhookEvent(
                true, eventId, eventType, orderNo, firstNonBlank(map, "subscriptionNo"),
                gpOrderId, token, null, firstLong(map, "refundAmountCents"), null, map
        );
    }

    @Override
    public AckResult cancelAgreement(String externalAgreementNo, String userId) {
        // TODO [Google Play Developer API v3]: call purchases.subscriptions.cancel
        log.info("[ACL-STUB][GOOGLE_PLAY] cancelAgreement purchaseToken={}, userId={}", externalAgreementNo, userId);
        return new AckResult(true, "Google Play stub subscription cancelled: " + externalAgreementNo);
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        // TODO [Google Play Developer API v3]: call orders.refund
        if (isSandbox(loadConfig(PaymentChannel.GOOGLE_PLAY))) {
            return new RefundResult(true, "GP_RF_STUB_" + command.refundNo(), null);
        }
        return new RefundResult(false, null,
                "Production Google Play refund requires Developer API OAuth2 service account");
    }

    private String normalizeType(String raw) {
        if (raw == null || "4".equals(raw) || "SUBSCRIPTION_PURCHASED".equalsIgnoreCase(raw)
                || "ONE_TIME_PRODUCT_PURCHASED".equalsIgnoreCase(raw) || "PAYMENT_SUCCEEDED".equalsIgnoreCase(raw)) {
            return "PAYMENT_SUCCEEDED";
        }
        if ("2".equals(raw) || "SUBSCRIPTION_RENEWED".equalsIgnoreCase(raw)) {
            return "SUBSCRIPTION_RENEWED";
        }
        if ("3".equals(raw) || "SUBSCRIPTION_CANCELED".equalsIgnoreCase(raw) || "SUBSCRIPTION_CANCELLED".equalsIgnoreCase(raw)) {
            return "SUBSCRIPTION_CANCELLED";
        }
        if ("12".equals(raw) || "SUBSCRIPTION_REVOKED".equalsIgnoreCase(raw) || "REFUNDED".equalsIgnoreCase(raw)) {
            return "REFUNDED";
        }
        return raw.toUpperCase();
    }
}
