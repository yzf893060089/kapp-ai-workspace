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
 * WeChat Pay v3 ACL client (empty/stub implementation ready for wechatpay-java SDK wiring).
 */
@Component
public class WechatPaymentClient extends AbstractStubPaymentClient {

    private static final Logger log = LoggerFactory.getLogger(WechatPaymentClient.class);

    public WechatPaymentClient(ObjectMapper objectMapper, ChannelConfigMapper channelConfigMapper) {
        super(objectMapper, channelConfigMapper);
    }

    @Override
    public PaymentChannel channel() {
        return PaymentChannel.WECHAT_PAY;
    }

    @Override
    public PrepayResult prepay(PrepayCommand cmd) {
        ChannelConfigPO cfg = loadConfig(PaymentChannel.WECHAT_PAY);
        boolean autoRenew = cmd.billingMode() == BillingMode.AUTO_RENEW;
        // TODO [WeChat Pay v3 SDK]: call AppServiceExtension.prepayWithRequestPayment / Papay entrust sign
        log.info("[ACL-STUB][WECHAT_PAY] prepay orderNo={}, amount={}, autoRenew={}",
                cmd.orderNo(), cmd.amount().cents(), autoRenew);

        String prepayId = "wx_prepay_stub_" + cmd.orderNo();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("integrationMode", INTEGRATION_MODE_STUB);
        payload.put("channel", PaymentChannel.WECHAT_PAY.name());
        payload.put("appId", cfg.getAppId());
        payload.put("mchId", cfg.getMerchantOrBundleId());
        payload.put("outTradeNo", cmd.orderNo());
        payload.put("amountTotalCents", cmd.amount().cents());
        payload.put("prepayId", prepayId);
        payload.put("notifyUrl", cfg.getNotifyUrl());
        payload.put("sandbox", isSandbox(cfg));
        if (autoRenew) {
            payload.put("contractCode", "WX_CTR_" + cmd.orderNo());
            payload.put("entrustPlanId", cmd.externalBasePlanId() != null ? cmd.externalBasePlanId() : "WX_ENTRUST_DEFAULT");
        }
        return new PrepayResult(true, prepayId, toJson(payload), payload, null);
    }

    @Override
    public QueryResult queryOrder(String orderNo, String channelTradeNo) {
        // TODO [WeChat Pay v3 SDK]: call AppService.queryOrderByOutTradeNo
        log.info("[ACL-STUB][WECHAT_PAY] queryOrder orderNo={}", orderNo);
        return new QueryResult(true, "NOTPAY", channelTradeNo,
                "WX_CTR_" + orderNo, null, "{\"stub\":true,\"trade_state\":\"NOTPAY\"}", null);
    }

    @Override
    public AckResult closeOrder(String orderNo) {
        // TODO [WeChat Pay v3 SDK]: call AppService.closeOrder
        log.info("[ACL-STUB][WECHAT_PAY] closeOrder orderNo={}", orderNo);
        return new AckResult(true, "WeChat Pay stub closeOrder acknowledged: " + orderNo);
    }

    @Override
    public IapVerifyResult verifyIapReceipt(IapVerifyCommand command) {
        return new IapVerifyResult(false, null, null, null, "{}",
                "WeChat Pay does not support mobile IAP receipt verification");
    }

    @Override
    public WebhookEvent parseWebhook(String rawPayload, Map<String, String> headers) {
        // TODO [WeChat Pay v3 SDK]: verify Wechatpay-Signature & decrypt resource using AEAD_AES_256_GCM
        ChannelConfigPO cfg = loadConfig(PaymentChannel.WECHAT_PAY);
        Map<String, Object> map = parseJsonMap(rawPayload);
        String sig = headers != null ? headers.get("wechatpay-signature") : null;
        if (!isSandbox(cfg) && (sig == null || sig.isBlank())) {
            return new WebhookEvent(false, null, "UNKNOWN", null, null, null, null, null, null,
                    "Missing Wechatpay-Signature header in non-sandbox mode", map);
        }

        String eventId = firstNonBlank(map, "eventId", "id", "notify_id");
        if (eventId == null) {
            eventId = IdGenerator.nextId("WX_EVT_");
        }
        String orderNo = firstNonBlank(map, "orderNo", "out_trade_no");
        String eventType = normalizeType(firstNonBlank(map, "eventType", "event_type", "trade_state"));
        String tradeNo = firstNonBlank(map, "channelTradeNo", "transaction_id");
        if (tradeNo == null && orderNo != null) {
            tradeNo = "WX_TRD_" + orderNo;
        }
        String agreementNo = firstNonBlank(map, "agreementNo", "contract_id", "contractCode");
        if (agreementNo == null && orderNo != null) {
            agreementNo = "WX_CTR_" + orderNo;
        }
        return new WebhookEvent(
                true, eventId, eventType, orderNo,
                firstNonBlank(map, "subscriptionNo"), tradeNo, agreementNo,
                firstNonBlank(map, "buyerId", "openid"),
                firstLong(map, "refundAmountCents"), null, map
        );
    }

    @Override
    public AckResult cancelAgreement(String externalAgreementNo, String userId) {
        // TODO [WeChat Pay v3 SDK]: call Papay terminate contract endpoint
        log.info("[ACL-STUB][WECHAT_PAY] cancelAgreement contractId={}, userId={}", externalAgreementNo, userId);
        return new AckResult(true, "WeChat entrust contract terminated: " + externalAgreementNo);
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        // TODO [WeChat Pay v3 SDK]: call RefundService.create
        if (isSandbox(loadConfig(PaymentChannel.WECHAT_PAY))) {
            return new RefundResult(true, "WX_RF_STUB_" + command.refundNo(), null);
        }
        return new RefundResult(false, null, "Production WeChat Pay v3 refund requires APIv3 mch key & certificate");
    }

    private String normalizeType(String raw) {
        if (raw == null || "SUCCESS".equalsIgnoreCase(raw) || "TRANSACTION.SUCCESS".equalsIgnoreCase(raw)
                || "PAYMENT_SUCCEEDED".equalsIgnoreCase(raw)) {
            return "PAYMENT_SUCCEEDED";
        }
        if ("REFUND.SUCCESS".equalsIgnoreCase(raw) || "REFUNDED".equalsIgnoreCase(raw)) {
            return "REFUNDED";
        }
        if ("CONTRACT.TERMINATE".equalsIgnoreCase(raw) || "SUBSCRIPTION_CANCELLED".equalsIgnoreCase(raw)) {
            return "SUBSCRIPTION_CANCELLED";
        }
        return raw.toUpperCase();
    }
}
