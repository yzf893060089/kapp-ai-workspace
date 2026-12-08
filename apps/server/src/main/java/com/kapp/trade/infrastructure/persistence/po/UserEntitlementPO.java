package com.kapp.trade.infrastructure.persistence.po;

import java.time.LocalDateTime;

public class UserEntitlementPO {
    private Long id;
    private String userId;
    private String vipLevel;
    private String status;
    private LocalDateTime effectiveStartAt;
    private LocalDateTime effectiveEndAt;
    private Integer totalDaysGranted;
    private String lastOrderNo;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getVipLevel() { return vipLevel; }
    public void setVipLevel(String vipLevel) { this.vipLevel = vipLevel; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getEffectiveStartAt() { return effectiveStartAt; }
    public void setEffectiveStartAt(LocalDateTime effectiveStartAt) { this.effectiveStartAt = effectiveStartAt; }
    public LocalDateTime getEffectiveEndAt() { return effectiveEndAt; }
    public void setEffectiveEndAt(LocalDateTime effectiveEndAt) { this.effectiveEndAt = effectiveEndAt; }
    public Integer getTotalDaysGranted() { return totalDaysGranted; }
    public void setTotalDaysGranted(Integer totalDaysGranted) { this.totalDaysGranted = totalDaysGranted; }
    public String getLastOrderNo() { return lastOrderNo; }
    public void setLastOrderNo(String lastOrderNo) { this.lastOrderNo = lastOrderNo; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
