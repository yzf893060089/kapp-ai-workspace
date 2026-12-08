package com.kapp.trade.domain.model;

import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.OrderStatus;
import com.kapp.trade.domain.enums.OrderType;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.model.TradeDomainEvents.DomainEvent;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TradeOrderAggregate {

    private final Long id;
    private final String orderNo;
    private final String userId;
    private final String userNickname;
    private final Long planId;
    private final String planCode;
    private final String planName;
    private final BillingMode billingMode;
    private final PeriodType periodType;
    private final int durationDays;
    private final OrderType orderType;
    private Long subscriptionId;
    private final PaymentChannel channel;
    private final Money amount;
    private OrderStatus status;
    private String channelTradeNo;
    private final String idempotencyKey;
    private LocalDateTime paidAt;
    private final LocalDateTime expireAt;
    private LocalDateTime closedAt;
    private final String remark;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    private TradeOrderAggregate(Long id, String orderNo, String userId, String userNickname,
                                Long planId, String planCode, String planName,
                                BillingMode billingMode, PeriodType periodType, int durationDays,
                                OrderType orderType, Long subscriptionId, PaymentChannel channel,
                                Money amount, OrderStatus status, String channelTradeNo,
                                String idempotencyKey, LocalDateTime paidAt, LocalDateTime expireAt,
                                LocalDateTime closedAt, String remark,
                                LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.orderNo = orderNo;
        this.userId = userId;
        this.userNickname = userNickname;
        this.planId = planId;
        this.planCode = planCode;
        this.planName = planName;
        this.billingMode = billingMode;
        this.periodType = periodType;
        this.durationDays = durationDays;
        this.orderType = orderType;
        this.subscriptionId = subscriptionId;
        this.channel = channel;
        this.amount = amount;
        this.status = status;
        this.channelTradeNo = channelTradeNo;
        this.idempotencyKey = idempotencyKey;
        this.paidAt = paidAt;
        this.expireAt = expireAt;
        this.closedAt = closedAt;
        this.remark = remark;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static TradeOrderAggregate createInitialPurchase(String orderNo, String userId, String userNickname,
                                                            MembershipSku sku, PaymentChannel channel,
                                                            Money payableAmount, String idempotencyKey,
                                                            String remark, int expireMinutes, LocalDateTime now) {
        if (userId == null || userId.isBlank()) {
            throw TradeException.badRequest("INVALID_USER", "userId 不能为空");
        }
        if (payableAmount == null || !payableAmount.isPositive()) {
            throw TradeException.badRequest("INVALID_AMOUNT", "订单支付金额必须大于 0");
        }
        TradeOrderAggregate agg = new TradeOrderAggregate(
                null, orderNo, userId.trim(), userNickname,
                sku.getPlanId(), sku.getPlanCode(), sku.getPlanName(),
                sku.getBillingMode(), sku.getPeriodType(), sku.getDurationDays(),
                OrderType.INITIAL_PURCHASE, null, channel,
                payableAmount, OrderStatus.PENDING_PAY, null,
                idempotencyKey.trim(), null, now.plusMinutes(expireMinutes),
                null, remark, now, now
        );
        agg.domainEvents.add(TradeDomainEvents.OrderCreated.of(
                orderNo, agg.userId, sku.getPlanCode(), channel.name(),
                payableAmount.cents(), payableAmount.currency(), now
        ));
        return agg;
    }

    public static TradeOrderAggregate reconstitute(Long id, String orderNo, String userId, String userNickname,
                                                   Long planId, String planCode, String planName,
                                                   BillingMode billingMode, PeriodType periodType, int durationDays,
                                                   OrderType orderType, Long subscriptionId, PaymentChannel channel,
                                                   Money amount, OrderStatus status, String channelTradeNo,
                                                   String idempotencyKey, LocalDateTime paidAt, LocalDateTime expireAt,
                                                   LocalDateTime closedAt, String remark,
                                                   LocalDateTime createdAt, LocalDateTime updatedAt) {
        return new TradeOrderAggregate(id, orderNo, userId, userNickname, planId, planCode, planName,
                billingMode, periodType, durationDays, orderType, subscriptionId, channel, amount, status,
                channelTradeNo, idempotencyKey, paidAt, expireAt, closedAt, remark, createdAt, updatedAt);
    }

    public void verifyOwnedBy(String actorUserId) {
        if (actorUserId == null || !this.userId.equals(actorUserId)) {
            throw TradeException.forbidden("无权操作其他用户的交易订单");
        }
    }

    public boolean markPaid(String channelTradeNo, Long subscriptionId, LocalDateTime paidAt) {
        if (this.status == OrderStatus.PAID) {
            return false;
        }
        if (this.status != OrderStatus.PENDING_PAY) {
            throw TradeException.badRequest("INVALID_ORDER_STATUS", "订单当前状态不允许确认支付: " + this.status);
        }
        this.status = OrderStatus.PAID;
        this.channelTradeNo = channelTradeNo;
        if (subscriptionId != null) {
            this.subscriptionId = subscriptionId;
        }
        this.paidAt = paidAt;
        this.updatedAt = paidAt;
        this.domainEvents.add(TradeDomainEvents.OrderPaid.of(
                orderNo, userId, planCode, channel.name(), channelTradeNo,
                amount.cents(), amount.currency(), paidAt
        ));
        return true;
    }

    public void cancelByUser(String actorUserId, LocalDateTime now) {
        verifyOwnedBy(actorUserId);
        closeWithReason("USER_CANCELLED", now);
    }

    public void closeByAdmin(LocalDateTime now) {
        closeWithReason("ADMIN_CLOSED", now);
    }

    public boolean closeIfExpired(LocalDateTime now) {
        if (this.status != OrderStatus.PENDING_PAY || this.expireAt == null || !this.expireAt.isBefore(now)) {
            return false;
        }
        this.status = OrderStatus.CLOSED;
        this.closedAt = now;
        this.updatedAt = now;
        this.domainEvents.add(TradeDomainEvents.OrderClosed.of(orderNo, userId, "EXPIRED", now));
        return true;
    }

    private void closeWithReason(String reason, LocalDateTime now) {
        if (this.status == OrderStatus.CLOSED) {
            return;
        }
        if (this.status != OrderStatus.PENDING_PAY) {
            throw TradeException.badRequest("INVALID_ORDER_STATUS", "仅待支付订单允许关闭，当前状态: " + this.status);
        }
        this.status = OrderStatus.CLOSED;
        this.closedAt = now;
        this.updatedAt = now;
        this.domainEvents.add(TradeDomainEvents.OrderClosed.of(orderNo, userId, reason, now));
    }

    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> copy = List.copyOf(domainEvents);
        domainEvents.clear();
        return copy;
    }

    public Long getId() { return id; }
    public String getOrderNo() { return orderNo; }
    public String getUserId() { return userId; }
    public String getUserNickname() { return userNickname; }
    public Long getPlanId() { return planId; }
    public String getPlanCode() { return planCode; }
    public String getPlanName() { return planName; }
    public BillingMode getBillingMode() { return billingMode; }
    public PeriodType getPeriodType() { return periodType; }
    public int getDurationDays() { return durationDays; }
    public OrderType getOrderType() { return orderType; }
    public Long getSubscriptionId() { return subscriptionId; }
    public PaymentChannel getChannel() { return channel; }
    public Money getAmount() { return amount; }
    public OrderStatus getStatus() { return status; }
    public String getChannelTradeNo() { return channelTradeNo; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public LocalDateTime getExpireAt() { return expireAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public String getRemark() { return remark; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
