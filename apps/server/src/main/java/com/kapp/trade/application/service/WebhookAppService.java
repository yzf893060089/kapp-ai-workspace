package com.kapp.trade.application.service;

import com.kapp.trade.application.dto.AdminDtos.RefundCreateRequest;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.WebhookProcessStatus;
import com.kapp.trade.domain.enums.WebhookVerifyStatus;
import com.kapp.trade.domain.model.SubscriptionAggregate;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.domain.model.TradeOrderAggregate;
import com.kapp.trade.domain.port.PaymentModels.WebhookEvent;
import com.kapp.trade.domain.port.PaymentRouterPort;
import com.kapp.trade.domain.port.SubscriptionRepository;
import com.kapp.trade.domain.port.TradeOrderRepository;
import com.kapp.trade.infrastructure.persistence.mapper.ChannelWebhookLogMapper;
import com.kapp.trade.infrastructure.persistence.po.ChannelWebhookLogPO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class WebhookAppService {

    private final ChannelWebhookLogMapper webhookLogMapper;
    private final PaymentRouterPort paymentRouter;
    private final FulfillmentAppService fulfillmentAppService;
    private final SubscriptionAppService subscriptionAppService;
    private final RefundAppService refundAppService;
    private final SubscriptionRepository subscriptionRepository;
    private final TradeOrderRepository orderRepository;

    public WebhookAppService(ChannelWebhookLogMapper webhookLogMapper,
                             PaymentRouterPort paymentRouter,
                             FulfillmentAppService fulfillmentAppService,
                             SubscriptionAppService subscriptionAppService,
                             RefundAppService refundAppService,
                             SubscriptionRepository subscriptionRepository,
                             TradeOrderRepository orderRepository) {
        this.webhookLogMapper = webhookLogMapper;
        this.paymentRouter = paymentRouter;
        this.fulfillmentAppService = fulfillmentAppService;
        this.subscriptionAppService = subscriptionAppService;
        this.refundAppService = refundAppService;
        this.subscriptionRepository = subscriptionRepository;
        this.orderRepository = orderRepository;
    }

    public PageResult<ChannelWebhookLogPO> queryLogs(String channel, String processStatus, String orderNo,
                                                     int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        int offset = (safePage - 1) * safeSize;
        List<ChannelWebhookLogPO> rows = webhookLogMapper.queryList(channel, processStatus, orderNo, offset, safeSize);
        long total = webhookLogMapper.countList(channel, processStatus, orderNo);
        return PageResult.of(rows, total, safePage, safeSize);
    }

    @Transactional
    public Map<String, Object> ingestWebhook(PaymentChannel channel, String payload, Map<String, String> headers) {
        WebhookEvent parsed = paymentRouter.route(channel).parseWebhook(payload, headers);
        String eventId = parsed.eventId() != null ? parsed.eventId() : "EVT_" + System.currentTimeMillis();

        ChannelWebhookLogPO existing = webhookLogMapper.findByChannelAndEventId(channel.name(), eventId);
        if (existing != null && WebhookProcessStatus.PROCESSED.name().equals(existing.getProcessStatus())) {
            return Map.of(
                    "eventId", eventId,
                    "status", WebhookProcessStatus.IGNORED_DUPLICATE.name(),
                    "orderNo", existing.getOrderNo() != null ? existing.getOrderNo() : "",
                    "message", "Duplicate webhook event ignored idempotently"
            );
        }

        LocalDateTime now = LocalDateTime.now();
        ChannelWebhookLogPO logEntry = existing != null ? existing : new ChannelWebhookLogPO();
        if (existing == null) {
            logEntry.setEventId(eventId);
            logEntry.setChannel(channel.name());
            logEntry.setEventType(parsed.eventType());
            logEntry.setOrderNo(parsed.orderNo());
            logEntry.setSubscriptionNo(parsed.subscriptionNo());
            logEntry.setVerifyStatus(parsed.verified() ? WebhookVerifyStatus.PASSED.name() : WebhookVerifyStatus.FAILED.name());
            logEntry.setProcessStatus(WebhookProcessStatus.RECEIVED.name());
            logEntry.setPayload(payload != null ? payload : "{}");
            logEntry.setReceivedAt(now);
            webhookLogMapper.insert(logEntry);
        }

        if (!parsed.verified()) {
            logEntry.setVerifyStatus(WebhookVerifyStatus.FAILED.name());
            logEntry.setProcessStatus(WebhookProcessStatus.FAILED.name());
            logEntry.setErrorMessage(parsed.errorMessage());
            logEntry.setProcessedAt(LocalDateTime.now());
            webhookLogMapper.updateProcessResult(logEntry);
            return Map.of("eventId", eventId, "status", WebhookProcessStatus.FAILED.name(), "error", parsed.errorMessage());
        }

        return executeParsedWebhook(logEntry, channel, parsed, payload);
    }

    @Transactional
    public Map<String, Object> replay(Long id) {
        ChannelWebhookLogPO logEntry = webhookLogMapper.findById(id);
        if (logEntry == null) {
            throw TradeException.notFound("回调日志不存在: " + id);
        }
        if (WebhookProcessStatus.PROCESSED.name().equals(logEntry.getProcessStatus())) {
            return Map.of("eventId", logEntry.getEventId(), "status", WebhookProcessStatus.IGNORED_DUPLICATE.name());
        }
        PaymentChannel channel = PaymentChannel.valueOf(logEntry.getChannel());
        WebhookEvent parsed = paymentRouter.route(channel).parseWebhook(logEntry.getPayload(), Map.of());
        return executeParsedWebhook(logEntry, channel, parsed, logEntry.getPayload());
    }

    private Map<String, Object> executeParsedWebhook(ChannelWebhookLogPO logEntry, PaymentChannel channel,
                                                     WebhookEvent parsed, String payload) {
        try {
            String resolvedOrderNo = parsed.orderNo();
            String resolvedSubNo = parsed.subscriptionNo();

            switch (parsed.eventType()) {
                case "PAYMENT_SUCCEEDED" -> {
                    if (resolvedOrderNo == null || resolvedOrderNo.isBlank()) {
                        throw TradeException.badRequest("MISSING_ORDER_NO", "支付成功通知缺少 orderNo");
                    }
                    TradeOrderAggregate paid = fulfillmentAppService.fulfillPaidOrder(
                            resolvedOrderNo, parsed.channelTradeNo(), parsed.externalAgreementNo(),
                            parsed.buyerId(), payload
                    );
                    if (paid.getSubscriptionId() != null) {
                        resolvedSubNo = subscriptionRepository.findById(paid.getSubscriptionId())
                                .map(SubscriptionAggregate::getSubscriptionNo).orElse(resolvedSubNo);
                    }
                }
                case "SUBSCRIPTION_RENEWED" -> {
                    SubscriptionAggregate sub = resolveSubscription(channel, parsed)
                            .orElseThrow(() -> TradeException.notFound("续期回调未匹配到订阅"));
                    var renewed = subscriptionAppService.simulateRenewal(sub.getSubscriptionNo());
                    resolvedSubNo = renewed.getSubscriptionNo();
                }
                case "SUBSCRIPTION_CANCELLED" -> {
                    Optional<SubscriptionAggregate> subOpt = resolveSubscription(channel, parsed);
                    if (subOpt.isPresent()) {
                        subscriptionAppService.cancelByAdmin(subOpt.get().getSubscriptionNo(), "渠道回调取消自动续费");
                        resolvedSubNo = subOpt.get().getSubscriptionNo();
                    }
                }
                case "REFUNDED" -> {
                    if (resolvedOrderNo != null) {
                        Optional<TradeOrderAggregate> orderOpt = orderRepository.findByOrderNo(resolvedOrderNo);
                        if (orderOpt.isPresent() && "PAID".equals(orderOpt.get().getStatus().name())) {
                            long amt = parsed.refundAmountCents() != null
                                    ? parsed.refundAmountCents() : orderOpt.get().getAmount().cents();
                            refundAppService.createRefund(new RefundCreateRequest(
                                    resolvedOrderNo, amt, "渠道回调通知退款", "webhook:" + channel.name(), true
                            ));
                        }
                    }
                }
                default -> {
                    // Audit-only event types remain recorded as PROCESSED.
                }
            }

            logEntry.setOrderNo(resolvedOrderNo);
            logEntry.setSubscriptionNo(resolvedSubNo);
            logEntry.setVerifyStatus(WebhookVerifyStatus.PASSED.name());
            logEntry.setProcessStatus(WebhookProcessStatus.PROCESSED.name());
            logEntry.setErrorMessage(null);
            logEntry.setProcessedAt(LocalDateTime.now());
            webhookLogMapper.updateProcessResult(logEntry);

            return Map.of(
                    "eventId", logEntry.getEventId(),
                    "eventType", parsed.eventType(),
                    "status", WebhookProcessStatus.PROCESSED.name(),
                    "orderNo", resolvedOrderNo != null ? resolvedOrderNo : "",
                    "subscriptionNo", resolvedSubNo != null ? resolvedSubNo : ""
            );
        } catch (Exception ex) {
            logEntry.setProcessStatus(WebhookProcessStatus.FAILED.name());
            logEntry.setErrorMessage(ex.getMessage());
            logEntry.setProcessedAt(LocalDateTime.now());
            webhookLogMapper.updateProcessResult(logEntry);
            return Map.of("eventId", logEntry.getEventId(), "status", WebhookProcessStatus.FAILED.name(), "error", ex.getMessage());
        }
    }

    private Optional<SubscriptionAggregate> resolveSubscription(PaymentChannel channel, WebhookEvent parsed) {
        if (parsed.subscriptionNo() != null && !parsed.subscriptionNo().isBlank()) {
            return subscriptionRepository.findBySubscriptionNo(parsed.subscriptionNo());
        }
        if (parsed.externalAgreementNo() != null && !parsed.externalAgreementNo().isBlank()) {
            return subscriptionRepository.findByChannelAgreement(channel, parsed.externalAgreementNo());
        }
        return Optional.empty();
    }
}
