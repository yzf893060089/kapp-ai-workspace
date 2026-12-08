package com.kapp.trade.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * All Domain Events grouped in one cohesive place for quick reading.
 */
public final class TradeDomainEvents {

    private TradeDomainEvents() {}

    public interface DomainEvent {
        String eventId();
        String aggregateType();
        String aggregateId();
        String eventType();
        LocalDateTime occurredAt();
    }

    public record OrderCreated(
            String eventId, String orderNo, String userId, String planCode,
            String channel, long amountCents, String currency, LocalDateTime occurredAt
    ) implements DomainEvent {
        public static OrderCreated of(String orderNo, String userId, String planCode, String channel,
                                      long amountCents, String currency, LocalDateTime now) {
            return new OrderCreated(UUID.randomUUID().toString(), orderNo, userId, planCode, channel, amountCents, currency, now);
        }
        @Override public String aggregateType() { return "TRADE_ORDER"; }
        @Override public String aggregateId() { return orderNo; }
        @Override public String eventType() { return "ORDER_CREATED"; }
    }

    public record OrderPaid(
            String eventId, String orderNo, String userId, String planCode,
            String channel, String channelTradeNo, long amountCents, String currency, LocalDateTime occurredAt
    ) implements DomainEvent {
        public static OrderPaid of(String orderNo, String userId, String planCode, String channel,
                                   String channelTradeNo, long amountCents, String currency, LocalDateTime now) {
            return new OrderPaid(UUID.randomUUID().toString(), orderNo, userId, planCode, channel, channelTradeNo, amountCents, currency, now);
        }
        @Override public String aggregateType() { return "TRADE_ORDER"; }
        @Override public String aggregateId() { return orderNo; }
        @Override public String eventType() { return "ORDER_PAID"; }
    }

    public record OrderClosed(
            String eventId, String orderNo, String userId, String closeReason, LocalDateTime occurredAt
    ) implements DomainEvent {
        public static OrderClosed of(String orderNo, String userId, String closeReason, LocalDateTime now) {
            return new OrderClosed(UUID.randomUUID().toString(), orderNo, userId, closeReason, now);
        }
        @Override public String aggregateType() { return "TRADE_ORDER"; }
        @Override public String aggregateId() { return orderNo; }
        @Override public String eventType() { return "ORDER_CLOSED"; }
    }

    public record SubscriptionActivated(
            String eventId, String subscriptionNo, String userId, String planCode,
            String channel, LocalDateTime periodEnd, LocalDateTime occurredAt
    ) implements DomainEvent {
        public static SubscriptionActivated of(String subscriptionNo, String userId, String planCode,
                                               String channel, LocalDateTime periodEnd, LocalDateTime now) {
            return new SubscriptionActivated(UUID.randomUUID().toString(), subscriptionNo, userId, planCode, channel, periodEnd, now);
        }
        @Override public String aggregateType() { return "SUBSCRIPTION"; }
        @Override public String aggregateId() { return subscriptionNo; }
        @Override public String eventType() { return "SUBSCRIPTION_ACTIVATED"; }
    }

    public record SubscriptionRenewed(
            String eventId, String subscriptionNo, String userId, int renewalCount,
            LocalDateTime newPeriodEnd, LocalDateTime occurredAt
    ) implements DomainEvent {
        public static SubscriptionRenewed of(String subscriptionNo, String userId, int renewalCount,
                                             LocalDateTime newPeriodEnd, LocalDateTime now) {
            return new SubscriptionRenewed(UUID.randomUUID().toString(), subscriptionNo, userId, renewalCount, newPeriodEnd, now);
        }
        @Override public String aggregateType() { return "SUBSCRIPTION"; }
        @Override public String aggregateId() { return subscriptionNo; }
        @Override public String eventType() { return "SUBSCRIPTION_RENEWED"; }
    }

    public record SubscriptionCancelled(
            String eventId, String subscriptionNo, String userId, String cancelReason, LocalDateTime occurredAt
    ) implements DomainEvent {
        public static SubscriptionCancelled of(String subscriptionNo, String userId, String cancelReason, LocalDateTime now) {
            return new SubscriptionCancelled(UUID.randomUUID().toString(), subscriptionNo, userId, cancelReason, now);
        }
        @Override public String aggregateType() { return "SUBSCRIPTION"; }
        @Override public String aggregateId() { return subscriptionNo; }
        @Override public String eventType() { return "SUBSCRIPTION_CANCELLED"; }
    }
}
