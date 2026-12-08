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
 * Apple App Store IAP / StoreKit 2 / ASSN v2 ACL client (empty/stub implementation).
 */
@Component
public class AppleIapPaymentClient extends AbstractStubPaymentClient {

    private static final Logger log = LoggerFactory.getLogger(AppleIapPaymentClient.class);

    public AppleIapPaymentClient(ObjectMapper objectMapper, ChannelConfigMapper channelConfigMapper) {
        super(objectMapper, channelConfigMapper);
    }

    @Override
    public PaymentChannel channel() {
        return PaymentChannel.APPLE_IAP;
    }

    @Override
    public PrepayResult prepay(PrepayCommand cmd) {
        ChannelConfigPO cfg = loadConfig(PaymentChannel.APPLE_IAP);
        // Apple IAP initiates checkout client-side via StoreKit2 Product.purchase(options: [.appAccountToken])
        log.info("[ACL-STUB][APPLE_IAP] prepare StoreKit2 checkout orderNo={}, productId={}",
                cmd.orderNo(), cmd.externalProductId());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("integrationMode", INTEGRATION_MODE_STUB);
        payload.put("channel", PaymentChannel.APPLE_IAP.name());
        payload.put("bundleId", cfg.getAppId());
        payload.put("productId", cmd.externalProductId());
        payload.put("appAccountToken", cmd.orderNo());
        payload.put("orderNo", cmd.orderNo());
        payload.put("amountCents", cmd.amount().cents());
        payload.put("sandbox", isSandbox(cfg));
        return new PrepayResult(true, cmd.orderNo(), toJson(payload), payload, null);
    }

    @Override
    public QueryResult queryOrder(String orderNo, String channelTradeNo) {
        // TODO [Apple App Store Server API v2]: GET /inApps/v1/transactions/{transactionId}
        log.info("[ACL-STUB][APPLE_IAP] queryOrder orderNo={}, transactionId={}", orderNo, channelTradeNo);
        return new QueryResult(true, "PENDING_STOREKIT_CLIENT", channelTradeNo,
                null, null, "{\"stub\":true,\"note\":\"Awaiting client StoreKit2 verification\"}", null);
    }

    @Override
    public AckResult closeOrder(String orderNo) {
        return new AckResult(true, "Apple IAP local pending order closed: " + orderNo);
    }

    @Override
    public IapVerifyResult verifyIapReceipt(IapVerifyCommand cmd) {
        // TODO [Apple App Store Server API v2]: verify JWS signedTransactionInfo via SignedDataVerifier
        ChannelConfigPO cfg = loadConfig(PaymentChannel.APPLE_IAP);
        if (!isSandbox(cfg) && (cmd.signedTransactionOrReceipt() == null || cmd.signedTransactionOrReceipt().isBlank())) {
            return new IapVerifyResult(false, null, null, null, "{}", "Missing StoreKit2 signedTransactionInfo JWS");
        }
        String txId = (cmd.transactionId() != null && !cmd.transactionId().isBlank())
                ? cmd.transactionId() : "APPLE_TX_STUB_" + cmd.orderNo();
        String origTxId = (cmd.originalTransactionId() != null && !cmd.originalTransactionId().isBlank())
                ? cmd.originalTransactionId() : "APPLE_ORIG_STUB_" + cmd.orderNo();
        Map<String, Object> resp = Map.of(
                "integrationMode", INTEGRATION_MODE_STUB,
                "status", 0,
                "productId", cmd.productId() != null ? cmd.productId() : "",
                "transactionId", txId,
                "originalTransactionId", origTxId
        );
        return new IapVerifyResult(true, txId, origTxId, "apple_" + cmd.userId(), toJson(resp), null);
    }

    @Override
    public WebhookEvent parseWebhook(String rawPayload, Map<String, String> headers) {
        // TODO [Apple ASSN v2]: verify JWS signedPayload chain against Apple Root CA - G3
        ChannelConfigPO cfg = loadConfig(PaymentChannel.APPLE_IAP);
        Map<String, Object> map = parseJsonMap(rawPayload);
        String signedPayload = firstNonBlank(map, "signedPayload");
        if (!isSandbox(cfg) && (signedPayload == null || !signedPayload.contains("."))) {
            return new WebhookEvent(false, null, "UNKNOWN", null, null, null, null, null, null,
                    "Invalid Apple ASSN v2 JWS signedPayload in non-sandbox mode", map);
        }

        String eventId = firstNonBlank(map, "eventId", "notificationUUID");
        if (eventId == null) {
            eventId = IdGenerator.nextId("APPLE_EVT_");
        }
        String eventType = normalizeType(firstNonBlank(map, "eventType", "notificationType"));
        String orderNo = firstNonBlank(map, "orderNo", "appAccountToken");
        String origTxId = firstNonBlank(map, "originalTransactionId", "agreementNo");
        String txId = firstNonBlank(map, "transactionId", "channelTradeNo");
        if (txId == null && origTxId != null) {
            txId = origTxId;
        }
        return new WebhookEvent(
                true, eventId, eventType, orderNo, firstNonBlank(map, "subscriptionNo"),
                txId, origTxId, firstNonBlank(map, "appAccountToken"),
                firstLong(map, "refundAmountCents"), null, map
        );
    }

    @Override
    public AckResult cancelAgreement(String externalAgreementNo, String userId) {
        return new AckResult(true,
                "Apple subscription marked cancelled locally; user manages renewal in iOS Settings (origTx="
                        + externalAgreementNo + ")");
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        if (isSandbox(loadConfig(PaymentChannel.APPLE_IAP))) {
            return new RefundResult(true, "APPLE_RF_STUB_" + command.refundNo(), null);
        }
        return new RefundResult(false, null,
                "Apple IAP refunds must be initiated via Apple Support and confirmed via ASSN v2 REFUND webhook");
    }

    private String normalizeType(String raw) {
        if (raw == null || "SUBSCRIBED".equalsIgnoreCase(raw) || "ONE_TIME_CHARGE".equalsIgnoreCase(raw)
                || "PAYMENT_SUCCEEDED".equalsIgnoreCase(raw)) {
            return "PAYMENT_SUCCEEDED";
        }
        if ("DID_RENEW".equalsIgnoreCase(raw) || "SUBSCRIPTION_RENEWED".equalsIgnoreCase(raw)) {
            return "SUBSCRIPTION_RENEWED";
        }
        if ("DID_CHANGE_RENEWAL_STATUS".equalsIgnoreCase(raw) || "SUBSCRIPTION_CANCELLED".equalsIgnoreCase(raw)) {
            return "SUBSCRIPTION_CANCELLED";
        }
        if ("REFUND".equalsIgnoreCase(raw) || "REFUNDED".equalsIgnoreCase(raw)) {
            return "REFUNDED";
        }
        return raw.toUpperCase();
    }
}
