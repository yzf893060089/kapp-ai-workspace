package com.kapp.trade.domain.model;

import com.kapp.trade.domain.enums.EntitlementStatus;

import java.time.Duration;
import java.time.LocalDateTime;

public class UserEntitlementAggregate {

    private final Long id;
    private final String userId;
    private final String vipLevel;
    private EntitlementStatus status;
    private LocalDateTime effectiveStartAt;
    private LocalDateTime effectiveEndAt;
    private int totalDaysGranted;
    private String lastOrderNo;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private final boolean newlyCreated;

    private UserEntitlementAggregate(Long id, String userId, String vipLevel, EntitlementStatus status,
                                     LocalDateTime effectiveStartAt, LocalDateTime effectiveEndAt,
                                     int totalDaysGranted, String lastOrderNo,
                                     LocalDateTime createdAt, LocalDateTime updatedAt, boolean newlyCreated) {
        this.id = id;
        this.userId = userId;
        this.vipLevel = vipLevel;
        this.status = status;
        this.effectiveStartAt = effectiveStartAt;
        this.effectiveEndAt = effectiveEndAt;
        this.totalDaysGranted = totalDaysGranted;
        this.lastOrderNo = lastOrderNo;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.newlyCreated = newlyCreated;
    }

    public static UserEntitlementAggregate createEmpty(String userId, LocalDateTime now) {
        return new UserEntitlementAggregate(null, userId, "VIP", EntitlementStatus.EXPIRED,
                now, now, 0, null, now, now, true);
    }

    public static UserEntitlementAggregate reconstitute(Long id, String userId, String vipLevel, EntitlementStatus status,
                                                        LocalDateTime effectiveStartAt, LocalDateTime effectiveEndAt,
                                                        int totalDaysGranted, String lastOrderNo,
                                                        LocalDateTime createdAt, LocalDateTime updatedAt) {
        return new UserEntitlementAggregate(id, userId, vipLevel, status, effectiveStartAt, effectiveEndAt,
                totalDaysGranted, lastOrderNo, createdAt, updatedAt, false);
    }

    public void grantDays(int days, String orderNo, LocalDateTime now) {
        boolean currentlyEffective = this.status == EntitlementStatus.ACTIVE
                && this.effectiveEndAt != null && this.effectiveEndAt.isAfter(now);
        LocalDateTime baseEnd = currentlyEffective ? this.effectiveEndAt : now;
        if (!currentlyEffective || this.effectiveStartAt == null) {
            this.effectiveStartAt = now;
        }
        this.status = EntitlementStatus.ACTIVE;
        this.effectiveEndAt = baseEnd.plusDays(days);
        this.totalDaysGranted = this.totalDaysGranted + days;
        this.lastOrderNo = orderNo;
        this.updatedAt = now;
    }

    public void revokeDays(int days, String orderNo, LocalDateTime now) {
        LocalDateTime adjustedEnd = this.effectiveEndAt.minusDays(days);
        this.totalDaysGranted = Math.max(0, this.totalDaysGranted - days);
        this.lastOrderNo = orderNo;
        this.updatedAt = now;
        if (!adjustedEnd.isAfter(now)) {
            this.effectiveEndAt = now;
            this.status = EntitlementStatus.REVOKED;
        } else {
            this.effectiveEndAt = adjustedEnd;
        }
    }

    public boolean isEffectiveVip(LocalDateTime now) {
        return status == EntitlementStatus.ACTIVE && effectiveEndAt != null && effectiveEndAt.isAfter(now);
    }

    public long remainingDays(LocalDateTime now) {
        if (!isEffectiveVip(now)) {
            return 0L;
        }
        long hours = Duration.between(now, effectiveEndAt).toHours();
        return Math.max(1L, (hours + 23) / 24);
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public String getVipLevel() { return vipLevel; }
    public EntitlementStatus getStatus() { return status; }
    public LocalDateTime getEffectiveStartAt() { return effectiveStartAt; }
    public LocalDateTime getEffectiveEndAt() { return effectiveEndAt; }
    public int getTotalDaysGranted() { return totalDaysGranted; }
    public String getLastOrderNo() { return lastOrderNo; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public boolean isNewlyCreated() { return newlyCreated; }
}
