package com.kapp.trade.domain.model;

import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.enums.SubscriptionStatus;
import com.kapp.trade.domain.model.TradeDomainEvents.DomainEvent;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SubscriptionAggregate {

    private Long id;
    private final String subscriptionNo;
    private final String userId;
    private final Long planId;
    private final String planCode;
    private final String planName;
    private final PeriodType periodType;
    private final PaymentChannel channel;
    private final String externalAgreementNo;
    private SubscriptionStatus status;
    private boolean autoRenewEnabled;
    private LocalDateTime currentPeriodStart;
    private LocalDateTime currentPeriodEnd;
    private LocalDateTime nextBillingAt;
    private final Money renewPrice;
    private int renewalCount;
    private String cancelReason;
    private LocalDateTime cancelledAt;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    private SubscriptionAggregate(Long id, String subscriptionNo, String userId, Long planId, String planCode,
                                  String planName, PeriodType periodType, PaymentChannel channel,
                                  String externalAgreementNo, SubscriptionStatus status, boolean autoRenewEnabled,
                                  LocalDateTime currentPeriodStart, LocalDateTime currentPeriodEnd,
                                  LocalDateTime nextBillingAt, Money renewPrice, int renewalCount,
                                  String cancelReason, LocalDateTime cancelledAt,
                                  LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.subscriptionNo = subscriptionNo;
        this.userId = userId;
        this.planId = planId;
        this.planCode = planCode;
        this.planName = planName;
        this.periodType = periodType;
        this.channel = channel;
        this.externalAgreementNo = externalAgreementNo;
        this.status = status;
        this.autoRenewEnabled = autoRenewEnabled;
        this.currentPeriodStart = currentPeriodStart;
        this.currentPeriodEnd = currentPeriodEnd;
        this.nextBillingAt = nextBillingAt;
        this.renewPrice = renewPrice;
        this.renewalCount = renewalCount;
        this.cancelReason = cancelReason;
        this.cancelledAt = cancelledAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static SubscriptionAggregate activateNew(String subscriptionNo, String userId, Long planId,
                                                      String planCode, String planName, PeriodType periodType,
                                                      PaymentChannel channel, String externalAgreementNo,
                                                      Money renewPrice, int durationDays, LocalDateTime now) {
        LocalDateTime periodEnd = now.plusDays(durationDays);
        SubscriptionAggregate agg = new SubscriptionAggregate(
                null, subscriptionNo, userId, planId, planCode, planName, periodType, channel,
                externalAgreementNo, SubscriptionStatus.ACTIVE, true,
                now, periodEnd, periodEnd, renewPrice, 0, null, null, now, now
        );
        agg.domainEvents.add(TradeDomainEvents.SubscriptionActivated.of(
                subscriptionNo, userId, planCode, channel.name(), periodEnd, now
        ));
        return agg;
    }

    public static SubscriptionAggregate reconstitute(Long id, String subscriptionNo, String userId, Long planId,
                                                     String planCode, String planName, PeriodType periodType,
                                                     PaymentChannel channel, String externalAgreementNo,
                                                     SubscriptionStatus status, boolean autoRenewEnabled,
                                                     LocalDateTime currentPeriodStart, LocalDateTime currentPeriodEnd,
                                                     LocalDateTime nextBillingAt, Money renewPrice, int renewalCount,
                                                     String cancelReason, LocalDateTime cancelledAt,
                                                     LocalDateTime createdAt, LocalDateTime updatedAt) {
        return new SubscriptionAggregate(id, subscriptionNo, userId, planId, planCode, planName, periodType,
                channel, externalAgreementNo, status, autoRenewEnabled, currentPeriodStart, currentPeriodEnd,
                nextBillingAt, renewPrice, renewalCount, cancelReason, cancelledAt, createdAt, updatedAt);
    }

    public void renew(int durationDays, LocalDateTime now) {
        if (this.status == SubscriptionStatus.REVOKED) {
            throw TradeException.badRequest("SUBSCRIPTION_REVOKED", "订阅已被退款回收，无法续期");
        }
        LocalDateTime baseStart = (this.currentPeriodEnd != null && this.currentPeriodEnd.isAfter(now))
                ? this.currentPeriodEnd : now;
        LocalDateTime nextEnd = baseStart.plusDays(durationDays);
        this.status = SubscriptionStatus.ACTIVE;
        this.autoRenewEnabled = true;
        this.currentPeriodStart = baseStart;
        this.currentPeriodEnd = nextEnd;
        this.nextBillingAt = nextEnd;
        this.renewalCount = this.renewalCount + 1;
        this.updatedAt = now;
        this.domainEvents.add(TradeDomainEvents.SubscriptionRenewed.of(
                subscriptionNo, userId, renewalCount, nextEnd, now
        ));
    }

    public void cancelAutoRenewByUser(String actorUserId, String reason, LocalDateTime now) {
        if (actorUserId == null || !this.userId.equals(actorUserId)) {
            throw TradeException.forbidden("无权取消其他用户的订阅");
        }
        cancelWithStatus(SubscriptionStatus.CANCELLED, reason, "用户自助关闭自动续费", now);
    }

    public void cancelAutoRenewByAdmin(String reason, LocalDateTime now) {
        cancelWithStatus(SubscriptionStatus.CANCELLED, reason, "后台操作关闭自动续费", now);
    }

    public void revokeByRefund(String reason, LocalDateTime now) {
        cancelWithStatus(SubscriptionStatus.REVOKED, reason, "退款回收订阅权益", now);
    }

    private void cancelWithStatus(SubscriptionStatus targetStatus, String reason, String defaultReason, LocalDateTime now) {
        if (this.status == SubscriptionStatus.REVOKED || (this.status == targetStatus && !this.autoRenewEnabled)) {
            return;
        }
        String finalReason = (reason != null && !reason.isBlank()) ? reason.trim() : defaultReason;
        this.status = targetStatus;
        this.autoRenewEnabled = false;
        this.nextBillingAt = null;
        this.cancelReason = finalReason;
        this.cancelledAt = now;
        this.updatedAt = now;
        this.domainEvents.add(TradeDomainEvents.SubscriptionCancelled.of(subscriptionNo, userId, finalReason, now));
    }

    public boolean isActiveOrGrace() {
        return status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.GRACE_PERIOD;
    }

    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> copy = List.copyOf(domainEvents);
        domainEvents.clear();
        return copy;
    }

    public Long getId() { return id; }
    public void assignId(Long id) { this.id = id; }
    public String getSubscriptionNo() { return subscriptionNo; }
    public String getUserId() { return userId; }
    public Long getPlanId() { return planId; }
    public String getPlanCode() { return planCode; }
    public String getPlanName() { return planName; }
    public PeriodType getPeriodType() { return periodType; }
    public PaymentChannel getChannel() { return channel; }
    public String getExternalAgreementNo() { return externalAgreementNo; }
    public SubscriptionStatus getStatus() { return status; }
    public boolean isAutoRenewEnabled() { return autoRenewEnabled; }
    public LocalDateTime getCurrentPeriodStart() { return currentPeriodStart; }
    public LocalDateTime getCurrentPeriodEnd() { return currentPeriodEnd; }
    public LocalDateTime getNextBillingAt() { return nextBillingAt; }
    public Money getRenewPrice() { return renewPrice; }
    public int getRenewalCount() { return renewalCount; }
    public String getCancelReason() { return cancelReason; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
