package com.kapp.trade.application.service;

import com.kapp.trade.application.dto.AdminDtos.RefundCreateRequest;
import com.kapp.trade.common.IdGenerator;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.domain.enums.OrderStatus;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.RefundStatus;
import com.kapp.trade.domain.enums.TxStatus;
import com.kapp.trade.domain.enums.TxType;
import com.kapp.trade.domain.model.Money;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.domain.port.DomainEventPublisher;
import com.kapp.trade.domain.port.EntitlementRepository;
import com.kapp.trade.domain.port.PaymentModels.RefundCommand;
import com.kapp.trade.domain.port.PaymentModels.RefundResult;
import com.kapp.trade.domain.port.PaymentRouterPort;
import com.kapp.trade.domain.port.SubscriptionRepository;
import com.kapp.trade.infrastructure.persistence.mapper.PaymentTransactionMapper;
import com.kapp.trade.infrastructure.persistence.mapper.RefundOrderMapper;
import com.kapp.trade.infrastructure.persistence.mapper.TradeOrderMapper;
import com.kapp.trade.infrastructure.persistence.po.PaymentTransactionPO;
import com.kapp.trade.infrastructure.persistence.po.RefundOrderPO;
import com.kapp.trade.infrastructure.persistence.po.TradeOrderPO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RefundAppService {

    private final RefundOrderMapper refundMapper;
    private final TradeOrderMapper orderMapper;
    private final PaymentTransactionMapper txMapper;
    private final EntitlementRepository entitlementRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRouterPort paymentRouter;
    private final DomainEventPublisher eventPublisher;

    public RefundAppService(RefundOrderMapper refundMapper,
                            TradeOrderMapper orderMapper,
                            PaymentTransactionMapper txMapper,
                            EntitlementRepository entitlementRepository,
                            SubscriptionRepository subscriptionRepository,
                            PaymentRouterPort paymentRouter,
                            DomainEventPublisher eventPublisher) {
        this.refundMapper = refundMapper;
        this.orderMapper = orderMapper;
        this.txMapper = txMapper;
        this.entitlementRepository = entitlementRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRouter = paymentRouter;
        this.eventPublisher = eventPublisher;
    }

    public PageResult<RefundOrderPO> queryList(String orderNo, String channel, String refundStatus, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        int offset = (safePage - 1) * safeSize;
        List<RefundOrderPO> rows = refundMapper.queryList(orderNo, channel, refundStatus, offset, safeSize);
        long total = refundMapper.countList(orderNo, channel, refundStatus);
        return PageResult.of(rows, total, safePage, safeSize);
    }

    @Transactional
    public RefundOrderPO createRefund(RefundCreateRequest req) {
        TradeOrderPO order = orderMapper.findByOrderNo(req.orderNo().trim());
        if (order == null) {
            throw TradeException.notFound("订单不存在: " + req.orderNo());
        }
        if (!OrderStatus.PAID.name().equals(order.getOrderStatus())
                && !OrderStatus.PARTIAL_REFUNDED.name().equals(order.getOrderStatus())) {
            throw TradeException.badRequest("INVALID_ORDER_STATUS", "当前订单状态不允许退款: " + order.getOrderStatus());
        }

        long refundedAlready = refundMapper.sumSuccessAmountByOrderNo(order.getOrderNo());
        long remaining = order.getAmountCents() - refundedAlready;
        if (req.refundAmountCents() > remaining) {
            throw TradeException.badRequest("EXCEED_REFUNDABLE_AMOUNT",
                    "退款金额超出可退余额（可退 " + remaining + " 分，申请 " + req.refundAmountCents() + " 分）");
        }

        LocalDateTime now = LocalDateTime.now();
        RefundOrderPO refund = new RefundOrderPO();
        refund.setRefundNo(IdGenerator.nextId("RF"));
        refund.setOrderNo(order.getOrderNo());
        refund.setChannel(order.getChannel());
        refund.setRefundAmountCents(req.refundAmountCents());
        refund.setCurrency(order.getCurrency());
        refund.setRefundStatus(RefundStatus.PENDING.name());
        refund.setReason(req.reason().trim());
        refund.setOperator(req.operator() != null && !req.operator().isBlank() ? req.operator() : "admin");
        refund.setRevokeEntitlement(req.revokeEntitlement() ? 1 : 0);
        refund.setCreatedAt(now);
        refund.setUpdatedAt(now);
        refundMapper.insert(refund);

        RefundResult gatewayResult = paymentRouter.route(PaymentChannel.valueOf(order.getChannel())).refund(
                new RefundCommand(
                        refund.getRefundNo(), order.getOrderNo(), order.getChannelTradeNo(),
                        Money.ofCents(req.refundAmountCents(), order.getCurrency()),
                        Money.ofCents(order.getAmountCents(), order.getCurrency()),
                        req.reason()
                )
        );

        if (!gatewayResult.success()) {
            refund.setRefundStatus(RefundStatus.FAILED.name());
            refund.setFailReason(gatewayResult.errorMessage());
            refund.setUpdatedAt(LocalDateTime.now());
            refundMapper.updateResult(refund);
            throw TradeException.badRequest("REFUND_GATEWAY_ERROR", gatewayResult.errorMessage());
        }

        LocalDateTime doneAt = LocalDateTime.now();
        refund.setRefundStatus(RefundStatus.SUCCESS.name());
        refund.setChannelRefundNo(gatewayResult.channelRefundNo());
        refund.setRefundedAt(doneAt);
        refund.setUpdatedAt(doneAt);
        refundMapper.updateResult(refund);

        long totalAfter = refundedAlready + req.refundAmountCents();
        String nextStatus = totalAfter >= order.getAmountCents()
                ? OrderStatus.REFUNDED.name() : OrderStatus.PARTIAL_REFUNDED.name();
        orderMapper.updateRefundStatus(order.getOrderNo(), nextStatus, doneAt);

        PaymentTransactionPO tx = new PaymentTransactionPO();
        tx.setTxNo(IdGenerator.nextId("TX"));
        tx.setOrderNo(order.getOrderNo());
        tx.setChannel(order.getChannel());
        tx.setTxType(TxType.REFUND.name());
        tx.setAmountCents(req.refundAmountCents());
        tx.setCurrency(order.getCurrency());
        tx.setTxStatus(TxStatus.SUCCESS.name());
        tx.setChannelTradeNo(gatewayResult.channelRefundNo());
        tx.setCompletedAt(doneAt);
        tx.setCreatedAt(doneAt);
        tx.setUpdatedAt(doneAt);
        txMapper.insert(tx);

        if (req.revokeEntitlement()) {
            entitlementRepository.findByUserId(order.getUserId()).ifPresent(ent -> {
                ent.revokeDays(order.getDurationDays(), order.getOrderNo(), doneAt);
                entitlementRepository.save(ent);
            });
            if (order.getSubscriptionId() != null) {
                subscriptionRepository.findById(order.getSubscriptionId()).ifPresent(sub -> {
                    sub.revokeByRefund(req.reason(), doneAt);
                    subscriptionRepository.saveCancellation(sub);
                    eventPublisher.publishAll(sub.pullDomainEvents());
                });
            }
        }
        return refundMapper.findByRefundNo(refund.getRefundNo());
    }
}
