package com.kapp.trade.infrastructure.persistence.po;

import java.time.LocalDateTime;

public class ChannelConfigPO {
    private Long id;
    private String channel;
    private String displayName;
    private Integer enabled;
    private Integer sandboxMode;
    private Integer supportsAutoRenew;
    private String appId;
    private String merchantOrBundleId;
    private String notifyUrl;
    private String extraConfigJson;
    private String updatedBy;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public Integer getSandboxMode() { return sandboxMode; }
    public void setSandboxMode(Integer sandboxMode) { this.sandboxMode = sandboxMode; }
    public Integer getSupportsAutoRenew() { return supportsAutoRenew; }
    public void setSupportsAutoRenew(Integer supportsAutoRenew) { this.supportsAutoRenew = supportsAutoRenew; }
    public String getAppId() { return appId; }
    public void setAppId(String appId) { this.appId = appId; }
    public String getMerchantOrBundleId() { return merchantOrBundleId; }
    public void setMerchantOrBundleId(String merchantOrBundleId) { this.merchantOrBundleId = merchantOrBundleId; }
    public String getNotifyUrl() { return notifyUrl; }
    public void setNotifyUrl(String notifyUrl) { this.notifyUrl = notifyUrl; }
    public String getExtraConfigJson() { return extraConfigJson; }
    public void setExtraConfigJson(String extraConfigJson) { this.extraConfigJson = extraConfigJson; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
