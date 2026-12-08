package com.kapp.trade.application.service;

import com.kapp.trade.application.dto.ClientDtos.*;
import com.kapp.trade.common.IdGenerator;
import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.OrderStatus;
import com.kapp.trade.domain.enums.OrderType;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.TxStatus;
import com.kapp.trade.domain.enums.TxType;
import com.kapp.trade.domain.model.MembershipSku;
import com.kapp.trade.domain.model.Money;
import com.kapp.trade.domain.model.SubscriptionAggregate;
import com.kapp.trade.domain.model.TradeDomainEvents.DomainEvent;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.domain.model.TradeOrderAggregate;
import com.kapp.trade.domain.model.UserEntitlementAggregate;
import com.kapp.trade.domain.port.CatalogRepository;
import com.kapp.trade.domain.port.DomainEventPublisher;
import com.kapp.trade.domain.port.EntitlementRepository;
import com.kapp.trade.domain.port.PaymentModels.*;
import com.kapp.trade.domain.port.PaymentRouterPort;
import com.kapp.trade.domain.port.SubscriptionRepository;
import com.kapp.trade.domain.port.TradeOrderRepository;
import com.kapp.trade.infrastructure.persistence.mapper.PaymentTransactionMapper;
import com.kapp.trade.infrastructure.persistence.po.PaymentTransactionPO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Single transactional fulfillment engine shared across Webhook callbacks,
 * Apple/Google IAP verification, Admin Sandbox payments, and Auto-Renewal.
 */
@Service
public class FulfillmentAppService {

    private final TradeOrderRepository orderRepository;
    private final CatalogRepository catalogRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final EntitlementRepository entitlementRepository;
    private final PaymentTransactionMapper txMapper;
    private final PaymentRouterPort paymentRouter;
    private final DomainEventPublisher eventPublisher;

    public FulfillmentAppService(TradeOrderRepository orderRepository,
                                 CatalogRepository catalogRepository,
                                 SubscriptionRepository subscriptionRepository,
                                 EntitlementRepository entitlementRepository,
                                 PaymentTransactionMapper txMapper,
                                 PaymentRouterPort paymentRouter,
                                 DomainEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.catalogRepository = catalogRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.entitlementRepository = entitlementRepository;
        this.txMapper = txMapper;
        this.paymentRouter = paymentRouter;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TradeOrderAggregate fulfillPaidOrder(String orderNo, String channelTradeNo, String externalAgreementNo,
                                                String buyerId, String rawResponse) {
        TradeOrderAggregate order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> TradeException.notFound("订单不存在: " + orderNo));

        if (order.getStatus() == OrderStatus.PAID) {
            return order;
        }
        LocalDateTime now = LocalDateTime.now();
        List<DomainEvent> events = new ArrayList<>();

        Long subscriptionId = order.getSubscriptionId();
        if (order.getBillingMode() == BillingMode.AUTO_RENEW) {
            SubscriptionAggregate sub = activateOrRenewSubscription(order, externalAgreementNo, now);
            subscriptionId = sub.getId();
            events.addAll(sub.pullDomainEvents());
        }

        boolean marked = order.markPaid(channelTradeNo, subscriptionId, now);
        if (!marked || !orderRepository.markPaid(order)) {
            return orderRepository.findByOrderNo(orderNo).orElse(order);
        }
        events.addAll(order.pullDomainEvents());

        PaymentTransactionPO latestTx = txMapper.findLatestPayByOrderNo(orderNo);
        if (latestTx != null) {
            txMapper.markSuccess(latestTx.getTxNo(), channelTradeNo, buyerId, rawResponse, now, now);
        } else {
            PaymentTransactionPO tx = new PaymentTransactionPO();
            tx.setTxNo(IdGenerator.nextId("TX"));
            tx.setOrderNo(orderNo);
            tx.setChannel(order.getChannel().name());
            tx.setTxType(TxType.PAY.name());
            tx.setAmountCents(order.getAmount().cents());
            tx.setCurrency(order.getAmount().currency());
            tx.setTxStatus(TxStatus.SUCCESS.name());
            tx.setChannelTradeNo(channelTradeNo);
            tx.setChannelBuyerId(buyerId);
            tx.setRawResponse(rawResponse);
            tx.setCompletedAt(now);
            tx.setCreatedAt(now);
            tx.setUpdatedAt(now);
            txMapper.insert(tx);
        }

        UserEntitlementAggregate entitlement = entitlementRepository.findByUserId(order.getUserId())
                .orElseGet(() -> UserEntitlementAggregate.createEmpty(order.getUserId(), now));
        entitlement.grantDays(order.getDurationDays(), orderNo, now);
        entitlementRepository.save(entitlement);

        if (order.getBillingMode() == BillingMode.AUTO_RENEW) {
            catalogRepository.recordIntroOfferUsage(
                    order.getUserId(), order.getPeriodType(), order.getPlanCode(), order.getOrderNo(), now
            );
        }

        eventPublisher.publishAll(events);
        return orderRepository.findByOrderNo(orderNo).orElse(order);
    }

    @Transactional
    public OrderView verifyAppleIap(String userId, VerifyAppleCommand cmd) {
        TradeOrderAggregate order = requireIapOrder(userId, cmd.orderNo(), PaymentChannel.APPLE_IAP);
        IapVerifyResult result = paymentRouter.route(PaymentChannel.APPLE_IAP).verifyIapReceipt(
                new IapVerifyCommand(
                        PaymentChannel.APPLE_IAP, cmd.orderNo(), userId, cmd.productId(),
                        cmd.transactionId(), cmd.originalTransactionId(), cmd.signedTransactionInfo(),
                        null, null
                )
        );
        if (!result.verified()) {
            throw TradeException.badRequest("IAP_VERIFY_FAILED", result.errorMessage());
        }
        TradeOrderAggregate paid = fulfillPaidOrder(
                order.getOrderNo(), result.channelTradeNo(), result.externalAgreementNo(),
                result.buyerId(), result.rawResponseJson()
        );
        return toOrderView(paid);
    }

    @Transactional
    public OrderView verifyGooglePlay(String userId, VerifyGoogleCommand cmd) {
        TradeOrderAggregate order = requireIapOrder(userId, cmd.orderNo(), PaymentChannel.GOOGLE_PLAY);
        IapVerifyResult result = paymentRouter.route(PaymentChannel.GOOGLE_PLAY).verifyIapReceipt(
                new IapVerifyCommand(
                        PaymentChannel.GOOGLE_PLAY, cmd.orderNo(), userId, cmd.productId(),
                        cmd.googleOrderId(), null, null, cmd.purchaseToken(), cmd.packageName()
                )
        );
        if (!result.verified()) {
            throw TradeException.badRequest("IAP_VERIFY_FAILED", result.errorMessage());
        }
        TradeOrderAggregate paid = fulfillPaidOrder(
                order.getOrderNo(), result.channelTradeNo(), result.externalAgreementNo(),
                result.buyerId(), result.rawResponseJson()
        );
        return toOrderView(paid);
    }

    @Transactional(readOnly = true)
    public RestoreResult restoreIapPurchases(String userId, RestoreIapCommand cmd) {
        PaymentChannel channel;
        try {
            channel = PaymentChannel.valueOf(cmd.channel().trim().toUpperCase());
        } catch (Exception ex) {
            throw TradeException.badRequest("INVALID_CHANNEL", "无效渠道: " + cmd.channel());
        }
        if (channel != PaymentChannel.APPLE_IAP && channel != PaymentChannel.GOOGLE_PLAY) {
            throw TradeException.badRequest("INVALID_CHANNEL", "恢复购买仅支持 APPLE_IAP 或 GOOGLE_PLAY");
        }

        List<SubscriptionAggregate> userSubs = subscriptionRepository.findByUserId(userId).stream()
                .filter(s -> s.getChannel() == channel && s.isActiveOrGrace())
                .toList();
        int matched = userSubs.size();
        if (matched == 0 && cmd.externalAgreementOrToken() != null && !cmd.externalAgreementOrToken().isBlank()) {
            Optional<SubscriptionAggregate> byAgr = subscriptionRepository
                    .findByChannelAgreement(channel, cmd.externalAgreementOrToken().trim());
            if (byAgr.isPresent() && byAgr.get().getUserId().equals(userId) && byAgr.get().isActiveOrGrace()) {
                matched = 1;
            }
        }

        MembershipView membership = buildMembershipView(userId);
        boolean restored = matched > 0 || membership.vip();
        return new RestoreResult(
                restored, matched, membership,
                restored ? "已恢复您的有效会员权益" : "未检测到可恢复的有效内购订阅记录"
        );
    }

    public MembershipView buildMembershipView(String userId) {
        LocalDateTime now = LocalDateTime.now();
        UserEntitlementAggregate ent = entitlementRepository.findByUserId(userId)
                .orElseGet(() -> UserEntitlementAggregate.createEmpty(userId, now));
        List<SubscriptionView> subs = subscriptionRepository.findByUserId(userId).stream()
                .map(FulfillmentAppService::toSubscriptionView)
                .toList();
        return new MembershipView(
                userId, ent.isEffectiveVip(now), ent.getVipLevel(), ent.getStatus().name(),
                ent.getEffectiveStartAt(), ent.getEffectiveEndAt(), ent.remainingDays(now),
                ent.getTotalDaysGranted(), subs
        );
    }

    public static OrderView toOrderView(TradeOrderAggregate o) {
        return new OrderView(
                o.getOrderNo(), o.getPlanCode(), o.getPlanName(), o.getBillingMode().name(),
                o.getPeriodType().name(), o.getDurationDays(), o.getOrderType().name(), o.getChannel().name(),
                o.getAmount().cents(), o.getAmount().currency(), o.getStatus().name(), o.getChannelTradeNo(),
                o.getPaidAt(), o.getExpireAt(), o.getClosedAt(), o.getCreatedAt()
        );
    }

    public static SubscriptionView toSubscriptionView(SubscriptionAggregate s) {
        return new SubscriptionView(
                s.getSubscriptionNo(), s.getPlanCode(), s.getPlanName(), s.getPeriodType().name(),
                s.getChannel().name(), s.getStatus().name(), s.isAutoRenewEnabled(),
                s.getCurrentPeriodStart(), s.getCurrentPeriodEnd(), s.getNextBillingAt(),
                s.getRenewPrice().cents(), s.getRenewPrice().currency(), s.getRenewalCount()
        );
    }

    private TradeOrderAggregate requireIapOrder(String userId, String orderNo, PaymentChannel expectedChannel) {
        TradeOrderAggregate order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> TradeException.notFound("订单不存在: " + orderNo));
        order.verifyOwnedBy(userId);
        if (order.getChannel() != expectedChannel) {
            throw TradeException.badRequest("CHANNEL_MISMATCH", "订单支付渠道不是 " + expectedChannel.name());
        }
        return order;
    }

    private SubscriptionAggregate activateOrRenewSubscription(TradeOrderAggregate order,
                                                              String externalAgreementNo,
                                                              LocalDateTime now) {
        if (order.getSubscriptionId() != null) {
            Optional<SubscriptionAggregate> byId = subscriptionRepository.findById(order.getSubscriptionId());
            if (byId.isPresent() && order.getOrderType() == OrderType.AUTO_RENEWAL) {
                SubscriptionAggregate sub = byId.get();
                sub.renew(order.getDurationDays(), now);
                subscriptionRepository.saveRenewal(sub);
                return sub;
            }
        }
        Optional<SubscriptionAggregate> existing = subscriptionRepository
                .findActiveByUserAndChannelAndPlan(order.getUserId(), order.getChannel(), order.getPlanId());
        if (existing.isPresent()) {
            SubscriptionAggregate sub = existing.get();
            sub.renew(order.getDurationDays(), now);
            subscriptionRepository.saveRenewal(sub);
            return sub;
        }

        MembershipSku sku = catalogRepository.findByPlanId(order.getPlanId()).orElse(null);
        Money renewMoney = (sku != null && sku.getRenewPrice() != null) ? sku.getRenewPrice() : order.getAmount();
        String agreementNo = (externalAgreementNo != null && !externalAgreementNo.isBlank())
                ? externalAgreementNo : "AGR_" + order.getOrderNo();

        SubscriptionAggregate created = SubscriptionAggregate.activateNew(
                IdGenerator.nextId("SUB"), order.getUserId(), order.getPlanId(),
                order.getPlanCode(), order.getPlanName(), order.getPeriodType(),
                order.getChannel(), agreementNo, renewMoney, order.getDurationDays(), now
        );
        return subscriptionRepository.saveNew(created);
    }
}
