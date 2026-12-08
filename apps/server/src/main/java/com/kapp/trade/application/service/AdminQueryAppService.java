package com.kapp.trade.application.service;

import com.kapp.trade.application.dto.AdminDtos.*;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.infrastructure.persistence.mapper.ChannelConfigMapper;
import com.kapp.trade.infrastructure.persistence.mapper.DashboardMapper;
import com.kapp.trade.infrastructure.persistence.mapper.TradeOrderMapper;
import com.kapp.trade.infrastructure.persistence.mapper.UserEntitlementMapper;
import com.kapp.trade.infrastructure.persistence.po.ChannelConfigPO;
import com.kapp.trade.infrastructure.persistence.po.UserEntitlementPO;
import com.kapp.trade.common.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only dashboard/entitlement queries and channel configuration updates for B-side Admin.
 */
@Service
public class AdminQueryAppService {

    private final DashboardMapper dashboardMapper;
    private final TradeOrderMapper orderMapper;
    private final UserEntitlementMapper entitlementMapper;
    private final ChannelConfigMapper channelConfigMapper;

    public AdminQueryAppService(DashboardMapper dashboardMapper,
                                TradeOrderMapper orderMapper,
                                UserEntitlementMapper entitlementMapper,
                                ChannelConfigMapper channelConfigMapper) {
        this.dashboardMapper = dashboardMapper;
        this.orderMapper = orderMapper;
        this.entitlementMapper = entitlementMapper;
        this.channelConfigMapper = channelConfigMapper;
    }

    public Map<String, Object> getDashboardOverview() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", dashboardMapper.summaryMetrics());
        result.put("channelBreakdown", dashboardMapper.channelBreakdown());
        result.put("planBreakdown", dashboardMapper.planBreakdown());
        result.put("recentOrders", orderMapper.queryList(null, null, null, null, null, 0, 8));
        return result;
    }

    public PageResult<UserEntitlementPO> queryEntitlements(String userId, String status, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        int offset = (safePage - 1) * safeSize;
        List<UserEntitlementPO> rows = entitlementMapper.queryList(userId, status, offset, safeSize);
        long total = entitlementMapper.countList(userId, status);
        return PageResult.of(rows, total, safePage, safeSize);
    }

    public List<ChannelConfigPO> listChannels() {
        return channelConfigMapper.findAll();
    }

    @Transactional
    public ChannelConfigPO updateChannel(String channel, ChannelConfigUpdateRequest req) {
        try {
            PaymentChannel.valueOf(channel);
        } catch (IllegalArgumentException ex) {
            throw TradeException.badRequest("UNSUPPORTED_CHANNEL", "不支持的支付渠道: " + channel);
        }
        ChannelConfigPO existing = channelConfigMapper.findByChannel(channel);
        if (existing == null) {
            throw TradeException.notFound("未找到渠道配置: " + channel);
        }
        existing.setDisplayName(req.displayName().trim());
        existing.setEnabled(req.enabled());
        existing.setSandboxMode(req.sandboxMode());
        existing.setSupportsAutoRenew(req.supportsAutoRenew());
        existing.setAppId(req.appId().trim());
        existing.setMerchantOrBundleId(req.merchantOrBundleId().trim());
        existing.setNotifyUrl(req.notifyUrl().trim());
        existing.setExtraConfigJson(req.extraConfigJson());
        existing.setUpdatedBy(req.updatedBy() != null && !req.updatedBy().isBlank() ? req.updatedBy() : "admin");
        existing.setUpdatedAt(LocalDateTime.now());
        channelConfigMapper.update(existing);
        return channelConfigMapper.findByChannel(channel);
    }
}
