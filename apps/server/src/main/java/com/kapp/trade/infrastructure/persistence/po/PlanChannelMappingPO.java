package com.kapp.trade.infrastructure.persistence.po;

import java.time.LocalDateTime;

public class PlanChannelMappingPO {
    private Long id;
    private Long planId;
    private String channel;
    private String externalProductId;
    private String externalBasePlanId;
    private String externalOfferId;
    private Long channelPriceCents;
    private String currency;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getExternalProductId() { return externalProductId; }
    public void setExternalProductId(String externalProductId) { this.externalProductId = externalProductId; }
    public String getExternalBasePlanId() { return externalBasePlanId; }
    public void setExternalBasePlanId(String externalBasePlanId) { this.externalBasePlanId = externalBasePlanId; }
    public String getExternalOfferId() { return externalOfferId; }
    public void setExternalOfferId(String externalOfferId) { this.externalOfferId = externalOfferId; }
    public Long getChannelPriceCents() { return channelPriceCents; }
    public void setChannelPriceCents(Long channelPriceCents) { this.channelPriceCents = channelPriceCents; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
