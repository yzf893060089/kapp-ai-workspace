package com.kapp.trade.application.service;

import com.kapp.trade.application.dto.AdminDtos.*;
import com.kapp.trade.application.dto.ClientDtos.*;
import com.kapp.trade.common.IdGenerator;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.domain.enums.OrderStatus;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.TxStatus;
import com.kapp.trade.domain.enums.TxType;
import com.kapp.trade.domain.model.MembershipSku;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.domain.model.TradeOrderAggregate;
import com.kapp.trade.domain.port.CatalogRepository;
import com.kapp.trade.domain.port.DomainEventPublisher;
import com.kapp.trade.domain.port.PaymentModels.*;
import com.kapp.trade.domain.port.PaymentRouterPort;
import com.kapp.trade.domain.port.SubscriptionRepository;
import com.kapp.trade.domain.port.TradeOrderRepository;
import com.kapp.trade.domain.service.OrderPricingService;
import com.kapp.trade.domain.service.PlatformChannelPolicy;
import com.kapp.trade.infrastructure.persistence.mapper.ChannelConfigMapper;
import com.kapp.trade.infrastructure.persistence.mapper.PaymentTransactionMapper;
import com.kapp.trade.infrastructure.persistence.mapper.RefundOrderMapper;
import com.kapp.trade.infrastructure.persistence.mapper.SubscriptionMapper;
import com.kapp.trade.infrastructure.persistence.mapper.TradeOrderMapper;
import com.kapp.trade.infrastructure.persistence.po.ChannelConfigPO;
import com.kapp.trade.infrastructure.persistence.po.PaymentTransactionPO;
import com.kapp.trade.infrastructure.persistence.po.RefundOrderPO;
import com.kapp.trade.infrastructure.persistence.po.SubscriptionPO;
import com.kapp.trade.infrastructure.persistence.po.TradeOrderPO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Unified Order Application Service handling C-end checkout, cancel, status sync,
 * and B-side admin query, close, and sandbox simulation.
 */
@Service
public class TradeOrderAppService {

    private final TradeOrderRepository orderRepository;
    private final CatalogRepository catalogRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final ChannelConfigMapper channelConfigMapper;
    private final TradeOrderMapper orderMapper;
    private final PaymentTransactionMapper txMapper;
    private final SubscriptionMapper subscriptionMapper;
    private final RefundOrderMapper refundMapper;
    private final PaymentRouterPort paymentRouter;
    private final DomainEventPublisher eventPublisher;
    private final FulfillmentAppService fulfillmentAppService;
    private final OrderPricingService pricingService = new OrderPricingService();
    private final int orderExpireMinutes;

    public TradeOrderAppService(TradeOrderRepository orderRepository,
                                CatalogRepository catalogRepository,
                                SubscriptionRepository subscriptionRepository,
                                ChannelConfigMapper channelConfigMapper,
                                TradeOrderMapper orderMapper,
                                PaymentTransactionMapper txMapper,
                                SubscriptionMapper subscriptionMapper,
                                RefundOrderMapper refundMapper,
                                PaymentRouterPort paymentRouter,
                                DomainEventPublisher eventPublisher,
                                FulfillmentAppService fulfillmentAppService,
                                @Value("${trade.payment.order-expire-minutes:30}") int orderExpireMinutes) {
        this.orderRepository = orderRepository;
        this.catalogRepository = catalogRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.channelConfigMapper = channelConfigMapper;
        this.orderMapper = orderMapper;
        this.txMapper = txMapper;
        this.subscriptionMapper = subscriptionMapper;
        this.refundMapper = refundMapper;
        this.paymentRouter = paymentRouter;
        this.eventPublisher = eventPublisher;
        this.fulfillmentAppService = fulfillmentAppService;
        this.orderExpireMinutes = orderExpireMinutes;
    }

    // ---- C-end Use Cases ----

    @Transactional
    public CheckoutResult checkout(CheckoutCommand cmd) {
        String idemKey = cmd.idempotencyKey().trim();
        Optional<TradeOrderAggregate> existingOpt = orderRepository.findByIdempotencyKey(idemKey);
        if (existingOpt.isPresent()) {
            TradeOrderAggregate existing = existingOpt.get();
            existing.verifyOwnedBy(cmd.userId());
            MembershipSku sku = catalogRepository.findByPlanId(existing.getPlanId())
                    .orElseThrow(() -> TradeException.notFound("商品不存在"));
            var decision = pricingService.price(sku, existing.getChannel(),
                    catalogRepository.hasUsedIntroOffer(existing.getUserId(), existing.getPeriodType()));
            PrepayResult prepay = invokePrepay(existing, sku, decision, cmd.returnUrl());
            return new CheckoutResult(
                    FulfillmentAppService.toOrderView(existing),
                    decision.introOfferApplied(), true, prepay.clientCheckoutPayload()
            );
        }

        PaymentChannel channel = parseChannel(cmd.channel());
        PlatformChannelPolicy.requirePlatformSupportsChannel(cmd.clientPlatform(), channel);

        ChannelConfigPO cfg = channelConfigMapper.findByChannel(channel.name());
        if (cfg == null || cfg.getEnabled() == null || cfg.getEnabled() != 1) {
            throw TradeException.badRequest("CHANNEL_DISABLED", "支付渠道已停用: " + channel.name());
        }

        MembershipSku sku = catalogRepository.findByPlanCode(cmd.planCode().trim())
                .orElseThrow(() -> TradeException.notFound("会员卡商品不存在: " + cmd.planCode()));

        if (sku.isAutoRenew()) {
            subscriptionRepository.findActiveAutoRenewForUserAndPlan(cmd.userId(), sku.getPlanId())
                    .ifPresent(sub -> {
                        throw TradeException.badRequest("DUPLICATE_ACTIVE_SUBSCRIPTION",
                                "您已开通有效的「" + sku.getPlanName() + "」连续包期（订阅号 " + sub.getSubscriptionNo() + "），无需重复开通");
                    });
        }

        boolean usedIntro = catalogRepository.hasUsedIntroOffer(cmd.userId(), sku.getPeriodType());
        var decision = pricingService.price(sku, channel, usedIntro);

        LocalDateTime now = LocalDateTime.now();
        TradeOrderAggregate order = TradeOrderAggregate.createInitialPurchase(
                IdGenerator.nextId("ORD"), cmd.userId(), cmd.userNickname(),
                sku, channel, decision.payableAmount(), idemKey, cmd.remark(), orderExpireMinutes, now
        );

        TradeOrderAggregate saved = orderRepository.saveNew(order);
        PrepayResult prepay = invokePrepay(saved, sku, decision, cmd.returnUrl());
        if (!prepay.accepted()) {
            throw TradeException.badRequest("PREPAY_FAILED", prepay.errorMessage());
        }

        PaymentTransactionPO tx = new PaymentTransactionPO();
        tx.setTxNo(IdGenerator.nextId("TX"));
        tx.setOrderNo(saved.getOrderNo());
        tx.setChannel(channel.name());
        tx.setTxType((channel == PaymentChannel.APPLE_IAP || channel == PaymentChannel.GOOGLE_PLAY)
                ? TxType.IAP_VERIFY.name() : TxType.PAY.name());
        tx.setAmountCents(saved.getAmount().cents());
        tx.setCurrency(saved.getAmount().currency());
        tx.setTxStatus(TxStatus.INIT.name());
        tx.setRawRequest(prepay.rawRequestJson());
        tx.setCreatedAt(now);
        tx.setUpdatedAt(now);
        txMapper.insert(tx);

        eventPublisher.publishAll(order.pullDomainEvents());
        return new CheckoutResult(
                FulfillmentAppService.toOrderView(saved),
                decision.introOfferApplied(), false, prepay.clientCheckoutPayload()
        );
    }

    public PageResult<OrderView> listUserOrders(String userId, String orderStatus, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 50);
        int offset = (safePage - 1) * safeSize;
        List<OrderView> records = orderRepository.findByUser(userId, orderStatus, offset, safeSize)
                .stream().map(FulfillmentAppService::toOrderView).toList();
        long total = orderRepository.countByUser(userId, orderStatus);
        return PageResult.of(records, total, safePage, safeSize);
    }

    public OrderView getUserOrderDetail(String userId, String orderNo) {
        TradeOrderAggregate order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> TradeException.notFound("订单不存在: " + orderNo));
        order.verifyOwnedBy(userId);
        return FulfillmentAppService.toOrderView(order);
    }

    @Transactional
    public PaySyncResult cancelByUser(String userId, String orderNo) {
        TradeOrderAggregate order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> TradeException.notFound("订单不存在: " + orderNo));
        order.cancelByUser(userId, LocalDateTime.now());
        if (orderRepository.markClosed(order)) {
            paymentRouter.route(order.getChannel()).closeOrder(order.getOrderNo());
            eventPublisher.publishAll(order.pullDomainEvents());
        }
        return new PaySyncResult(order.getOrderNo(), order.getStatus().name(), "CLOSED", false, "订单已取消");
    }

    @Transactional
    public PaySyncResult syncPaymentStatus(String userId, String orderNo) {
        TradeOrderAggregate order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> TradeException.notFound("订单不存在: " + orderNo));
        order.verifyOwnedBy(userId);
        if (order.getStatus() == OrderStatus.PAID) {
            return new PaySyncResult(orderNo, OrderStatus.PAID.name(), "PAID", false, "订单已支付");
        }
        if (order.getStatus() != OrderStatus.PENDING_PAY) {
            return new PaySyncResult(orderNo, order.getStatus().name(), order.getStatus().name(), false,
                    "订单已终态: " + order.getStatus().name());
        }
        QueryResult query = paymentRouter.route(order.getChannel())
                .queryOrder(order.getOrderNo(), order.getChannelTradeNo());
        if (query.isPaid()) {
            TradeOrderAggregate paid = fulfillmentAppService.fulfillPaidOrder(
                    order.getOrderNo(), query.channelTradeNo(), query.externalAgreementNo(),
                    query.buyerId(), query.rawResponseJson()
            );
            return new PaySyncResult(orderNo, paid.getStatus().name(), query.remoteStatus(), true,
                    "已通过三方查单补偿确认支付成功");
        }
        return new PaySyncResult(orderNo, order.getStatus().name(), query.remoteStatus(), false,
                "三方渠道暂未确认付款（当前仍为待支付）");
    }

    // ---- B-side Admin & Legacy /api/trade/v1 Use Cases ----

    public PageResult<TradeOrderPO> queryAdminOrders(String orderNo, String userId, String channel,
                                                     String orderStatus, String billingMode,
                                                     int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        int offset = (safePage - 1) * safeSize;
        List<TradeOrderPO> rows = orderMapper.queryList(orderNo, userId, channel, orderStatus, billingMode, offset, safeSize);
        long total = orderMapper.countList(orderNo, userId, channel, orderStatus, billingMode);
        return PageResult.of(rows, total, safePage, safeSize);
    }

    public OrderDetailView getAdminOrderDetail(String orderNo) {
        TradeOrderPO order = orderMapper.findByOrderNo(orderNo);
        if (order == null) {
            throw TradeException.notFound("订单不存在: " + orderNo);
        }
        List<PaymentTransactionPO> txs = txMapper.findByOrderNo(orderNo);
        SubscriptionPO sub = order.getSubscriptionId() != null ? subscriptionMapper.findById(order.getSubscriptionId()) : null;
        List<RefundOrderPO> refunds = refundMapper.findByOrderNo(orderNo);
        return new OrderDetailView(order, txs, sub, refunds);
    }

    @Transactional
    public TradeOrderPO closeByAdmin(String orderNo) {
        TradeOrderAggregate order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> TradeException.notFound("订单不存在: " + orderNo));
        order.closeByAdmin(LocalDateTime.now());
        if (orderRepository.markClosed(order)) {
            paymentRouter.route(order.getChannel()).closeOrder(order.getOrderNo());
            eventPublisher.publishAll(order.pullDomainEvents());
        }
        return orderMapper.findByOrderNo(orderNo);
    }

    @Transactional
    public AdminCreateOrderResponse createLegacyOrder(LegacyCreateOrderRequest req) {
        CheckoutResult res = checkout(new CheckoutCommand(
                req.userId(), req.userNickname(), "ALL", req.planCode(),
                req.channel(), req.idempotencyKey(), req.returnUrl(), req.remark()
        ));
        return new AdminCreateOrderResponse(
                orderMapper.findByOrderNo(res.order().orderNo()),
                res.channelCheckoutPayload(),
                res.deduplicated()
        );
    }

    @Transactional
    public AdminCreateOrderResponse sandboxCreateAndPay(SandboxOrderRequest req) {
        String idemKey = "sandbox_" + UUID.randomUUID();
        CheckoutResult created = checkout(new CheckoutCommand(
                req.userId(),
                req.userNickname() != null && !req.userNickname().isBlank() ? req.userNickname() : req.userId(),
                "ALL", req.planCode(), req.channel(), idemKey, null,
                req.remark() != null ? req.remark() : "后台沙箱下单"
        ));
        if (req.autoPay()) {
            String orderNo = created.order().orderNo();
            fulfillmentAppService.fulfillPaidOrder(
                    orderNo,
                    "SBX_" + created.order().channel() + "_" + orderNo,
                    "AGR_" + orderNo,
                    "sbx_" + req.userId(),
                    "{\"sandbox\":true}"
            );
        }
        return new AdminCreateOrderResponse(
                orderMapper.findByOrderNo(created.order().orderNo()),
                created.channelCheckoutPayload(),
                false
        );
    }

    public TradeOrderPO findOrderPO(String orderNo) {
        return orderMapper.findByOrderNo(orderNo);
    }

    private PrepayResult invokePrepay(TradeOrderAggregate order, MembershipSku sku,
                                    OrderPricingService.PricingDecision decision, String returnUrl) {
        return paymentRouter.route(order.getChannel()).prepay(new PrepayCommand(
                order.getOrderNo(), order.getUserId(), sku.getPlanCode(), sku.getPlanName(),
                sku.getBillingMode(), order.getChannel(), order.getAmount(),
                decision.externalProductId(), decision.externalBasePlanId(), decision.externalOfferId(),
                returnUrl, "127.0.0.1"
        ));
    }

    private PaymentChannel parseChannel(String raw) {
        try {
            return PaymentChannel.valueOf(raw.trim().toUpperCase());
        } catch (Exception ex) {
            throw TradeException.badRequest("UNSUPPORTED_CHANNEL", "无效支付渠道: " + raw);
        }
    }
}
