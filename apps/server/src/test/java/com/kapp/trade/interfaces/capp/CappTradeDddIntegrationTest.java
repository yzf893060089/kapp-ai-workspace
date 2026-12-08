package com.kapp.trade.interfaces.capp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kapp.trade.application.job.OrderTimeoutJob;
import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.OrderStatus;
import com.kapp.trade.domain.enums.OrderType;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.model.Money;
import com.kapp.trade.domain.model.TradeOrderAggregate;
import com.kapp.trade.domain.port.TradeOrderRepository;
import com.kapp.trade.infrastructure.persistence.mapper.TradeEventOutboxMapper;
import com.kapp.trade.infrastructure.persistence.mapper.TradeOrderMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CappTradeDddIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TradeEventOutboxMapper outboxMapper;

    @Autowired
    private TradeOrderMapper rawOrderMapper;

    @Autowired
    private TradeOrderRepository orderRepository;

    @Autowired
    private OrderTimeoutJob timeoutJob;

    @Test
    void shouldFilterChannelsByPlatformAndEnforceSingleIntroOffer() throws Exception {
        mockMvc.perform(get("/api/capp/v1/plans")
                        .header("X-User-Id", "u_capp_ios_01")
                        .header("X-Client-Platform", "IOS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clientPlatform").value("IOS"))
                .andExpect(jsonPath("$.data.channels.length()").value(1))
                .andExpect(jsonPath("$.data.channels[0].channel").value("APPLE_IAP"))
                .andExpect(jsonPath("$.data.plans[?(@.planCode=='VIP_MONTH_AUTO')].eligibleForIntroPrice").value(true))
                .andExpect(jsonPath("$.data.plans[?(@.planCode=='VIP_MONTH_AUTO')].displayPriceCents").value(1500));

        mockMvc.perform(get("/api/capp/v1/channels")
                        .header("X-Client-Platform", "ANDROID"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3));

        mockMvc.perform(post("/api/capp/v1/orders")
                        .header("X-User-Id", "u_capp_and_01")
                        .header("X-Client-Platform", "ANDROID")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "planCode", "VIP_MONTH_ONCE",
                                "channel", "APPLE_IAP",
                                "idempotencyKey", "capp_plat_rej_01"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PLATFORM_CHANNEL_NOT_ALLOWED"));
    }

    @Test
    void shouldRunCompleteAlipayDddCheckoutWebhookOutboxIntroOfferAndCancelFlow() throws Exception {
        String userId = "u_capp_flow_01";
        String checkoutBody = objectMapper.writeValueAsString(Map.of(
                "planCode", "VIP_MONTH_AUTO",
                "channel", "ALIPAY",
                "idempotencyKey", "capp_idem_ali_01"
        ));
        MvcResult checkoutRes = mockMvc.perform(post("/api/capp/v1/orders")
                        .header("X-User-Id", userId)
                        .header("X-User-Nickname", "DDD用户")
                        .header("X-Client-Platform", "ANDROID")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.introOfferApplied").value(true))
                .andExpect(jsonPath("$.data.deduplicated").value(false))
                .andExpect(jsonPath("$.data.order.amountCents").value(1500))
                .andExpect(jsonPath("$.data.channelCheckoutPayload.integrationMode").value("STUB_EMPTY_IMPL"))
                .andReturn();

        String orderNo = objectMapper.readTree(checkoutRes.getResponse().getContentAsString())
                .path("data").path("order").path("orderNo").asText();
        assertThat(outboxMapper.countByAggregateId(orderNo)).isEqualTo(1);

        mockMvc.perform(post("/api/capp/v1/orders")
                        .header("X-User-Id", userId)
                        .header("X-Client-Platform", "ANDROID")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deduplicated").value(true))
                .andExpect(jsonPath("$.data.order.orderNo").value(orderNo));

        mockMvc.perform(get("/api/capp/v1/orders/" + orderNo)
                        .header("X-User-Id", "u_other_attacker"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/capp/v1/orders/" + orderNo + "/sync-status")
                        .header("X-User-Id", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("PENDING_PAY"))
                .andExpect(jsonPath("$.data.syncedToPaid").value(false));

        MvcResult webhookRes = mockMvc.perform(post("/api/capp/v1/webhooks/alipay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "eventId", "EVT_CAPP_ALI_01",
                                "orderNo", orderNo,
                                "trade_status", "TRADE_SUCCESS"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSED"))
                .andReturn();

        String subNo = objectMapper.readTree(webhookRes.getResponse().getContentAsString())
                .path("data").path("subscriptionNo").asText();
        assertThat(subNo).startsWith("SUB");
        assertThat(outboxMapper.countByAggregateId(orderNo)).isEqualTo(2);
        assertThat(outboxMapper.countByAggregateId(subNo)).isEqualTo(1);

        mockMvc.perform(get("/api/capp/v1/membership")
                        .header("X-User-Id", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vip").value(true))
                .andExpect(jsonPath("$.data.totalDaysGranted").value(30))
                .andExpect(jsonPath("$.data.subscriptions[0].subscriptionNo").value(subNo));

        mockMvc.perform(post("/api/capp/v1/orders")
                        .header("X-User-Id", userId)
                        .header("X-Client-Platform", "ANDROID")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "planCode", "VIP_MONTH_AUTO",
                                "channel", "WECHAT_PAY",
                                "idempotencyKey", "capp_idem_dup_sub"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_ACTIVE_SUBSCRIPTION"));

        mockMvc.perform(post("/api/capp/v1/subscriptions/" + subNo + "/cancel")
                        .header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"暂不需要自动续费\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.autoRenewEnabled").value(false));

        assertThat(outboxMapper.countByAggregateId(subNo)).isEqualTo(2);

        mockMvc.perform(get("/api/capp/v1/plans")
                        .header("X-User-Id", userId)
                        .header("X-Client-Platform", "ANDROID"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plans[?(@.planCode=='VIP_MONTH_AUTO')].eligibleForIntroPrice").value(false))
                .andExpect(jsonPath("$.data.plans[?(@.planCode=='VIP_MONTH_AUTO')].displayPriceCents").value(1900));
    }

    @Test
    void shouldSupportUserCancelIapVerifyRestoreAndTimeoutAutoClose() throws Exception {
        String userId = "u_capp_iap_02";

        MvcResult unpaidRes = mockMvc.perform(post("/api/capp/v1/orders")
                        .header("X-User-Id", userId)
                        .header("X-Client-Platform", "ANDROID")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "planCode", "VIP_MONTH_ONCE",
                                "channel", "WECHAT_PAY",
                                "idempotencyKey", "capp_cancel_01"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String cancelOrderNo = objectMapper.readTree(unpaidRes.getResponse().getContentAsString())
                .path("data").path("order").path("orderNo").asText();

        mockMvc.perform(post("/api/capp/v1/orders/" + cancelOrderNo + "/cancel")
                        .header("X-User-Id", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("CLOSED"));

        MvcResult appleRes = mockMvc.perform(post("/api/capp/v1/orders")
                        .header("X-User-Id", userId)
                        .header("X-Client-Platform", "IOS")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "planCode", "VIP_YEAR_AUTO",
                                "channel", "APPLE_IAP",
                                "idempotencyKey", "capp_apple_01"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String appleOrderNo = objectMapper.readTree(appleRes.getResponse().getContentAsString())
                .path("data").path("order").path("orderNo").asText();

        mockMvc.perform(post("/api/capp/v1/iap/apple/verify")
                        .header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderNo", appleOrderNo,
                                "productId", "com.kapp.vip.year.auto",
                                "transactionId", "APP_TX_CAPP_01",
                                "originalTransactionId", "APP_ORIG_CAPP_01"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("PAID"));

        mockMvc.perform(post("/api/capp/v1/iap/restore")
                        .header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "channel", "APPLE_IAP",
                                "externalAgreementOrToken", "APP_ORIG_CAPP_01"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.restored").value(true))
                .andExpect(jsonPath("$.data.restoredSubscriptionCount").value(1));

        MvcResult expRes = mockMvc.perform(post("/api/capp/v1/orders")
                        .header("X-User-Id", userId)
                        .header("X-Client-Platform", "ANDROID")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "planCode", "VIP_QUARTER_ONCE",
                                "channel", "GOOGLE_PLAY",
                                "idempotencyKey", "capp_timeout_01"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String timeoutOrderNo = objectMapper.readTree(expRes.getResponse().getContentAsString())
                .path("data").path("order").path("orderNo").asText();

        TradeOrderAggregate expiredAgg = TradeOrderAggregate.reconstitute(
                null, "ORD_EXPIRED_TEST_01", userId, "TimeoutUser",
                2L, "VIP_QUARTER_ONCE", "普通季卡",
                BillingMode.ONE_TIME, PeriodType.QUARTERLY, 90,
                OrderType.INITIAL_PURCHASE, null, PaymentChannel.ALIPAY,
                Money.cny(6800), OrderStatus.PENDING_PAY,
                null, "capp_expired_direct_01", null,
                LocalDateTime.now().minusMinutes(5), null, "超时单测试",
                LocalDateTime.now().minusMinutes(35), LocalDateTime.now().minusMinutes(35)
        );
        orderRepository.saveNew(expiredAgg);

        int closed = timeoutJob.closeExpiredOrders();
        assertThat(closed).isGreaterThanOrEqualTo(1);
        assertThat(rawOrderMapper.findByOrderNo("ORD_EXPIRED_TEST_01").getOrderStatus()).isEqualTo("CLOSED");
        assertThat(rawOrderMapper.findByOrderNo(timeoutOrderNo).getOrderStatus()).isEqualTo("PENDING_PAY");
    }
}
