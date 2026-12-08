package com.kapp.trade.infrastructure.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kapp.trade.common.IdGenerator;
import com.kapp.trade.domain.enums.BillingMode;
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
 * Alipay ACL client (empty/stub implementation ready for Alipay EasySDK/OpenAPI wiring).
 */
@Component
public class AlipayPaymentClient extends AbstractStubPaymentClient {

    private static final Logger log = LoggerFactory.getLogger(AlipayPaymentClient.class);

    public AlipayPaymentClient(ObjectMapper objectMapper, ChannelConfigMapper channelConfigMapper) {
        super(objectMapper, channelConfigMapper);
    }

    @Override
    public PaymentChannel channel() {
        return PaymentChannel.ALIPAY;
    }

    @Override
    public PrepayResult prepay(PrepayCommand cmd) {
        ChannelConfigPO cfg = loadConfig(PaymentChannel.ALIPAY);
        boolean autoRenew = cmd.billingMode() == BillingMode.AUTO_RENEW;
        // TODO [Alipay SDK]: invoke AlipayClient.sdkExecute(AlipayTradeAppPayRequest / CYCLE_PAY_AUTH)
        log.info("[ACL-STUB][ALIPAY] prepay orderNo={}, amount={}, autoRenew={}",
                cmd.orderNo(), cmd.amount().cents(), autoRenew);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("integrationMode", INTEGRATION_MODE_STUB);
        payload.put("channel", PaymentChannel.ALIPAY.name());
        payload.put("appId", cfg.getAppId());
        payload.put("outTradeNo", cmd.orderNo());
        payload.put("totalAmountYuan", cmd.amount().toYuanString());
        payload.put("subject", cmd.planName());
        payload.put("productCode", autoRenew ? "CYCLE_PAY_AUTH" : "QUICK_MSECURITY_PAY");
        payload.put("notifyUrl", cfg.getNotifyUrl());
        payload.put("sandbox", isSandbox(cfg));
        if (autoRenew) {
            payload.put("externalAgreementNo", "ALI_AGR_" + cmd.orderNo());
        }
        payload.put("orderStr", "app_id=" + cfg.getAppId() + "&out_trade_no=" + cmd.orderNo() + "&sign_type=RSA2");
        return new PrepayResult(true, "ALI_PREPAY_STUB_" + cmd.orderNo(), toJson(payload), payload, null);
    }

    @Override
    public QueryResult queryOrder(String orderNo, String channelTradeNo) {
        // TODO [Alipay SDK]: invoke alipay.trade.query
        log.info("[ACL-STUB][ALIPAY] queryOrder orderNo={}", orderNo);
        return new QueryResult(true, "WAIT_BUYER_PAY", channelTradeNo,
                "ALI_AGR_" + orderNo, null, "{\"stub\":true,\"tradeStatus\":\"WAIT_BUYER_PAY\"}", null);
    }

    @Override
    public AckResult closeOrder(String orderNo) {
        // TODO [Alipay SDK]: invoke alipay.trade.close
        log.info("[ACL-STUB][ALIPAY] closeOrder orderNo={}", orderNo);
        return new AckResult(true, "Alipay stub closeOrder acknowledged: " + orderNo);
    }

    @Override
    public IapVerifyResult verifyIapReceipt(IapVerifyCommand command) {
        return new IapVerifyResult(false, null, null, null, "{}",
                "Alipay does not support mobile IAP receipt verification");
    }

    @Override
    public WebhookEvent parseWebhook(String rawPayload, Map<String, String> headers) {
        // TODO [Alipay SDK]: verify RSA2 signature via AlipaySignature.rsaCheckV1 / certCheckV1
        ChannelConfigPO cfg = loadConfig(PaymentChannel.ALIPAY);
        Map<String, Object> map = parseJsonMap(rawPayload);
        String sign = headers != null ? headers.getOrDefault("x-alipay-sign", firstNonBlank(map, "sign")) : null;
        if (!isSandbox(cfg) && (sign == null || sign.isBlank())) {
            return new WebhookEvent(false, null, "UNKNOWN", null, null, null, null, null, null,
                    "Missing Alipay RSA2 signature in non-sandbox mode", map);
        }

        String eventId = firstNonBlank(map, "eventId", "notify_id", "msg_id");
        if (eventId == null) {
            eventId = IdGenerator.nextId("ALI_EVT_");
        }
        String orderNo = firstNonBlank(map, "orderNo", "out_trade_no");
        String eventType = normalizeType(firstNonBlank(map, "eventType", "trade_status"));
        String tradeNo = firstNonBlank(map, "channelTradeNo", "trade_no");
        if (tradeNo == null && orderNo != null) {
            tradeNo = "ALI_TRD_" + orderNo;
        }
        String agreementNo = firstNonBlank(map, "agreementNo", "externalAgreementNo", "agreement_no");
        if (agreementNo == null && orderNo != null) {
            agreementNo = "ALI_AGR_" + orderNo;
        }
        return new WebhookEvent(
                true, eventId, eventType, orderNo,
                firstNonBlank(map, "subscriptionNo"), tradeNo, agreementNo,
                firstNonBlank(map, "buyerId", "buyer_id"),
                firstLong(map, "refundAmountCents"), null, map
        );
    }

    @Override
    public AckResult cancelAgreement(String externalAgreementNo, String userId) {
        // TODO [Alipay SDK]: invoke alipay.user.agreement.unsign
        log.info("[ACL-STUB][ALIPAY] cancelAgreement agreementNo={}, userId={}", externalAgreementNo, userId);
        return new AckResult(true, "Alipay withholding agreement unbound: " + externalAgreementNo);
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        // TODO [Alipay SDK]: invoke alipay.trade.refund
        if (isSandbox(loadConfig(PaymentChannel.ALIPAY))) {
            return new RefundResult(true, "ALI_RF_STUB_" + command.refundNo(), null);
        }
        return new RefundResult(false, null, "Production Alipay RSA2 gateway requires live merchant private key");
    }

    private String normalizeType(String raw) {
        if (raw == null || "TRADE_SUCCESS".equalsIgnoreCase(raw) || "PAYMENT_SUCCEEDED".equalsIgnoreCase(raw)) {
            return "PAYMENT_SUCCEEDED";
        }
        if ("TRADE_CLOSED".equalsIgnoreCase(raw) || "REFUNDED".equalsIgnoreCase(raw)) {
            return "REFUNDED";
        }
        if ("AGREEMENT_UNSIGN".equalsIgnoreCase(raw) || "SUBSCRIPTION_CANCELLED".equalsIgnoreCase(raw)) {
            return "SUBSCRIPTION_CANCELLED";
        }
        return raw.toUpperCase();
    }
}
