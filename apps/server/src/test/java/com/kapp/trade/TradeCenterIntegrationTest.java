package com.kapp.trade;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kapp.trade.infrastructure.persistence.mapper.UserEntitlementMapper;
import com.kapp.trade.infrastructure.persistence.po.UserEntitlementPO;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TradeCenterIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserEntitlementMapper entitlementMapper;

    @Test
    @Order(1)
    void shouldLoadAll6SeededPlansAnd4Channels() throws Exception {
        mockMvc.perform(get("/api/admin/v1/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.total").value(6));

        mockMvc.perform(get("/api/admin/v1/channels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4));

        mockMvc.perform(get("/api/admin/v1/dashboard/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.totalOrders").exists())
                .andExpect(jsonPath("$.data.channelBreakdown.length()").value(4));
    }

    @Test
    void shouldCreatePlanValidateAutoRenewAndSaveChannelMappings() throws Exception {
        String invalidPlan = objectMapper.writeValueAsString(Map.of(
                "planCode", "VIP_TEST_INVALID",
                "planName", "测试无效连续卡",
                "billingMode", "AUTO_RENEW",
                "periodType", "MONTHLY",
                "durationDays", 30,
                "listPriceCents", 3000,
                "salePriceCents", 1500
        ));
        mockMvc.perform(post("/api/admin/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPlan))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RENEW_PRICE"));

        String validPlan = objectMapper.writeValueAsString(Map.of(
                "planCode", "VIP_CUSTOM_30",
                "planName", "定制体验月卡",
                "description", "测试新建商品",
                "billingMode", "ONE_TIME",
                "periodType", "MONTHLY",
                "durationDays", 30,
                "listPriceCents", 3000,
                "salePriceCents", 1990,
                "sortOrder", 99
        ));
        MvcResult createRes = mockMvc.perform(post("/api/admin/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPlan))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.planCode").value("VIP_CUSTOM_30"))
                .andReturn();

        long planId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(patch("/api/admin/v1/plans/" + planId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OFF_SALE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OFF_SALE"));

        mockMvc.perform(put("/api/admin/v1/plans/" + planId + "/channel-mappings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "mappings", java.util.List.of(
                                        Map.of("channel", "APPLE_IAP", "externalProductId", "com.kapp.custom.30",
                                                "channelPriceCents", 2200, "currency", "CNY", "enabled", 1)
                                )
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.channel=='APPLE_IAP')].externalProductId").value("com.kapp.custom.30"));
    }

    @Test
    void shouldHandleIdempotentOrderAndAlipayWebhookAndRefund() throws Exception {
        String createBody = objectMapper.writeValueAsString(Map.of(
                "userId", "u_test_alipay",
                "userNickname", "支付宝测试用户",
                "planCode", "VIP_MONTH_ONCE",
                "channel", "ALIPAY",
                "idempotencyKey", "idem_alipay_test_001"
        ));

        MvcResult res1 = mockMvc.perform(post("/api/trade/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deduplicated").value(false))
                .andExpect(jsonPath("$.data.channelPayParams.channel").value("ALIPAY"))
                .andReturn();
        String orderNo = objectMapper.readTree(res1.getResponse().getContentAsString())
                .path("data").path("order").path("orderNo").asText();

        mockMvc.perform(post("/api/trade/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deduplicated").value(true))
                .andExpect(jsonPath("$.data.order.orderNo").value(orderNo));

        String webhookPayload = objectMapper.writeValueAsString(Map.of(
                "eventId", "EVT_TEST_ALI_001",
                "orderNo", orderNo,
                "trade_status", "TRADE_SUCCESS",
                "trade_no", "20261207_ALI_999"
        ));
        mockMvc.perform(post("/api/trade/v1/webhooks/alipay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSED"));

        mockMvc.perform(post("/api/trade/v1/webhooks/alipay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IGNORED_DUPLICATE"));

        UserEntitlementPO entAfterPay = entitlementMapper.findByUserId("u_test_alipay");
        assertThat(entAfterPay).isNotNull();
        assertThat(entAfterPay.getStatus()).isEqualTo("ACTIVE");
        assertThat(entAfterPay.getTotalDaysGranted()).isEqualTo(30);

        mockMvc.perform(post("/api/admin/v1/refunds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderNo", orderNo,
                                "refundAmountCents", 2500,
                                "reason", "测试全额退款",
                                "revokeEntitlement", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refundStatus").value("SUCCESS"));

        mockMvc.perform(get("/api/admin/v1/orders/" + orderNo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.orderStatus").value("REFUNDED"));

        UserEntitlementPO entAfterRefund = entitlementMapper.findByUserId("u_test_alipay");
        assertThat(entAfterRefund.getStatus()).isEqualTo("REVOKED");
        assertThat(entAfterRefund.getTotalDaysGranted()).isEqualTo(0);

        mockMvc.perform(post("/api/admin/v1/refunds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderNo", orderNo,
                                "refundAmountCents", 100,
                                "reason", "重复退款校验",
                                "revokeEntitlement", false
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldSupportWechatAutoRenewLifecycleAndAppleGoogleIap() throws Exception {
        MvcResult wxOrderRes = mockMvc.perform(post("/api/trade/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "userId", "u_test_wx",
                                "planCode", "VIP_MONTH_AUTO",
                                "channel", "WECHAT_PAY",
                                "idempotencyKey", "idem_wx_auto_001"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channelPayParams.prepayId").exists())
                .andReturn();
        String wxOrderNo = objectMapper.readTree(wxOrderRes.getResponse().getContentAsString())
                .path("data").path("order").path("orderNo").asText();

        MvcResult wxWebhookRes = mockMvc.perform(post("/api/trade/v1/webhooks/wechat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "eventId", "EVT_TEST_WX_001",
                                "orderNo", wxOrderNo,
                                "trade_state", "SUCCESS"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSED"))
                .andReturn();
        String subNo = objectMapper.readTree(wxWebhookRes.getResponse().getContentAsString())
                .path("data").path("subscriptionNo").asText();
        assertThat(subNo).startsWith("SUB");

        mockMvc.perform(post("/api/admin/v1/subscriptions/" + subNo + "/simulate-renewal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.renewalCount").value(1));

        UserEntitlementPO wxEnt = entitlementMapper.findByUserId("u_test_wx");
        assertThat(wxEnt.getTotalDaysGranted()).isEqualTo(60);

        mockMvc.perform(post("/api/admin/v1/subscriptions/" + subNo + "/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"单测关闭续费\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.autoRenewEnabled").value(0));

        MvcResult appleOrderRes = mockMvc.perform(post("/api/trade/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "userId", "u_test_apple",
                                "planCode", "VIP_QUARTER_AUTO",
                                "channel", "APPLE_IAP",
                                "idempotencyKey", "idem_apple_001"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channelPayParams.productId").value("com.kapp.vip.quarter.auto"))
                .andReturn();
        String appleOrderNo = objectMapper.readTree(appleOrderRes.getResponse().getContentAsString())
                .path("data").path("order").path("orderNo").asText();

        mockMvc.perform(post("/api/trade/v1/iap/apple/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderNo", appleOrderNo,
                                "userId", "u_test_apple",
                                "productId", "com.kapp.vip.quarter.auto",
                                "transactionId", "2000000888111",
                                "originalTransactionId", "2000000888000"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("PAID"));

        MvcResult gpOrderRes = mockMvc.perform(post("/api/trade/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "userId", "u_test_gp",
                                "planCode", "VIP_YEAR_ONCE",
                                "channel", "GOOGLE_PLAY",
                                "idempotencyKey", "idem_gp_001"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channelPayParams.productId").value("vip_once_year"))
                .andReturn();
        JsonNode gpNode = objectMapper.readTree(gpOrderRes.getResponse().getContentAsString());
        String gpOrderNo = gpNode.path("data").path("order").path("orderNo").asText();

        mockMvc.perform(post("/api/trade/v1/iap/google/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderNo", gpOrderNo,
                                "userId", "u_test_gp",
                                "productId", "vip_once_year",
                                "purchaseToken", "gp_tok_test_001"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("PAID"));
    }
}
