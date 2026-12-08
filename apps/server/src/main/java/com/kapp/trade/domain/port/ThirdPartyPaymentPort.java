package com.kapp.trade.domain.port;

import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.port.PaymentModels.*;

import java.util.Map;

/**
 * Pure domain Anti-Corruption Layer (ACL) port encapsulating external payment providers.
 */
public interface ThirdPartyPaymentPort {
    PaymentChannel channel();
    PrepayResult prepay(PrepayCommand command);
    QueryResult queryOrder(String orderNo, String channelTradeNo);
    AckResult closeOrder(String orderNo);
    IapVerifyResult verifyIapReceipt(IapVerifyCommand command);
    WebhookEvent parseWebhook(String rawPayload, Map<String, String> headers);
    AckResult cancelAgreement(String externalAgreementNo, String userId);
    RefundResult refund(RefundCommand command);
}
