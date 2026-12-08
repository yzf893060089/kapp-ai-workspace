package com.kapp.trade.application.service;

import com.kapp.trade.application.dto.ClientDtos.SubscriptionView;
import com.kapp.trade.common.IdGenerator;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.OrderStatus;
import com.kapp.trade.domain.enums.OrderType;
import com.kapp.trade.domain.enums.SubscriptionStatus;
import com.kapp.trade.domain.model.MembershipSku;
import com.kapp.trade.domain.model.SubscriptionAggregate;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.domain.model.TradeOrderAggregate;
import com.kapp.trade.domain.port.CatalogRepository;
import com.kapp.trade.domain.port.DomainEventPublisher;
import com.kapp.trade.domain.port.PaymentModels.AckResult;
import com.kapp.trade.domain.port.PaymentRouterPort;
import com.kapp.trade.domain.port.SubscriptionRepository;
import com.kapp.trade.domain.port.TradeOrderRepository;
import com.kapp.trade.infrastructure.persistence.mapper.SubscriptionMapper;
import com.kapp.trade.infrastructure.persistence.po.SubscriptionPO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SubscriptionAppService {

    private final SubscriptionRepository subscriptionRepository;
    private final CatalogRepository catalogRepository;
    private final TradeOrderRepository orderRepository;
    private final SubscriptionMapper subscriptionMapper;
    private final PaymentRouterPort paymentRouter;
    private final DomainEventPublisher eventPublisher;
    private final FulfillmentAppService fulfillmentAppService;

    public SubscriptionAppService(SubscriptionRepository subscriptionRepository,
                                  CatalogRepository catalogRepository,
                                  TradeOrderRepository orderRepository,
                                  SubscriptionMapper subscriptionMapper,
                                  PaymentRouterPort paymentRouter,
                                  DomainEventPublisher eventPublisher,
                                  FulfillmentAppService fulfillmentAppService) {
        this.subscriptionRepository = subscriptionRepository;
        this.catalogRepository = catalogRepository;
        this.orderRepository = orderRepository;
        this.subscriptionMapper = subscriptionMapper;
        this.paymentRouter = paymentRouter;
        this.eventPublisher = eventPublisher;
        this.fulfillmentAppService = fulfillmentAppService;
    }

    public PageResult<SubscriptionPO> queryAdminList(String userId, String channel, String status, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        int offset = (safePage - 1) * safeSize;
        List<SubscriptionPO> rows = subscriptionMapper.queryList(userId, channel, status, offset, safeSize);
        long total = subscriptionMapper.countList(userId, channel, status);
        return PageResult.of(rows, total, safePage, safeSize);
    }

    @Transactional
    public SubscriptionPO simulateRenewal(String subscriptionNo) {
        SubscriptionAggregate sub = subscriptionRepository.findBySubscriptionNo(subscriptionNo)
                .orElseThrow(() -> TradeException.notFound("订阅记录不存在: " + subscriptionNo));
        if (sub.getStatus() != SubscriptionStatus.ACTIVE || !sub.isAutoRenewEnabled()) {
            throw TradeException.badRequest("SUBSCRIPTION_NOT_RENEWABLE", "仅处于 ACTIVE 且已开启自动续费的订阅可执行续期");
        }

        int durationDays = catalogRepository.findByPlanId(sub.getPlanId())
                .map(MembershipSku::getDurationDays).orElse(30);
        LocalDateTime now = LocalDateTime.now();

        TradeOrderAggregate renewalOrder = TradeOrderAggregate.reconstitute(
                null, IdGenerator.nextId("ORD"), sub.getUserId(), sub.getUserId(),
                sub.getPlanId(), sub.getPlanCode(), sub.getPlanName(),
                BillingMode.AUTO_RENEW, sub.getPeriodType(), durationDays,
                OrderType.AUTO_RENEWAL, sub.getId(), sub.getChannel(),
                sub.getRenewPrice(), OrderStatus.PENDING_PAY, null,
                "renew_" + subscriptionNo + "_" + UUID.randomUUID(),
                null, now.plusMinutes(30), null, "自动续期扣款订单 (" + subscriptionNo + ")",
                now, now
        );
        orderRepository.saveNew(renewalOrder);

        fulfillmentAppService.fulfillPaidOrder(
                renewalOrder.getOrderNo(),
                "RNW_" + renewalOrder.getOrderNo(),
                sub.getExternalAgreementNo(),
                sub.getUserId(),
                "{\"renewal\":true,\"subscriptionNo\":\"" + subscriptionNo + "\"}"
        );
        return subscriptionMapper.findBySubscriptionNo(subscriptionNo);
    }

    @Transactional
    public SubscriptionView cancelByUser(String userId, String subscriptionNo, String reason) {
        SubscriptionAggregate sub = subscriptionRepository.findBySubscriptionNo(subscriptionNo)
                .orElseThrow(() -> TradeException.notFound("订阅记录不存在: " + subscriptionNo));
        sub.cancelAutoRenewByUser(userId, reason, LocalDateTime.now());
        persistCancellation(sub);
        return FulfillmentAppService.toSubscriptionView(sub);
    }

    @Transactional
    public SubscriptionPO cancelByAdmin(String subscriptionNo, String reason) {
        SubscriptionAggregate sub = subscriptionRepository.findBySubscriptionNo(subscriptionNo)
                .orElseThrow(() -> TradeException.notFound("订阅记录不存在: " + subscriptionNo));
        sub.cancelAutoRenewByAdmin(reason, LocalDateTime.now());
        persistCancellation(sub);
        return subscriptionMapper.findBySubscriptionNo(subscriptionNo);
    }

    private void persistCancellation(SubscriptionAggregate sub) {
        AckResult ack = paymentRouter.route(sub.getChannel())
                .cancelAgreement(sub.getExternalAgreementNo(), sub.getUserId());
        if (!ack.success()) {
            throw TradeException.badRequest("CANCEL_FAILED", ack.message());
        }
        subscriptionRepository.saveCancellation(sub);
        eventPublisher.publishAll(sub.pullDomainEvents());
    }
}
