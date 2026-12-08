package com.kapp.trade.infrastructure.persistence.po;

import java.time.LocalDateTime;

public class MembershipPlanPO {
    private Long id;
    private String planCode;
    private String planName;
    private String description;
    private String billingMode;
    private String periodType;
    private Integer durationDays;
    private Long listPriceCents;
    private Long salePriceCents;
    private Long renewPriceCents;
    private String currency;
    private String status;
    private Integer sortOrder;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlanCode() { return planCode; }
    public void setPlanCode(String planCode) { this.planCode = planCode; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBillingMode() { return billingMode; }
    public void setBillingMode(String billingMode) { this.billingMode = billingMode; }
    public String getPeriodType() { return periodType; }
    public void setPeriodType(String periodType) { this.periodType = periodType; }
    public Integer getDurationDays() { return durationDays; }
    public void setDurationDays(Integer durationDays) { this.durationDays = durationDays; }
    public Long getListPriceCents() { return listPriceCents; }
    public void setListPriceCents(Long listPriceCents) { this.listPriceCents = listPriceCents; }
    public Long getSalePriceCents() { return salePriceCents; }
    public void setSalePriceCents(Long salePriceCents) { this.salePriceCents = salePriceCents; }
    public Long getRenewPriceCents() { return renewPriceCents; }
    public void setRenewPriceCents(Long renewPriceCents) { this.renewPriceCents = renewPriceCents; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
