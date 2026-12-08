package com.kapp.trade.application.service;

import com.kapp.trade.application.dto.AdminDtos.*;
import com.kapp.trade.application.dto.ClientDtos.*;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.enums.PlanStatus;
import com.kapp.trade.domain.model.MembershipSku;
import com.kapp.trade.domain.model.Money;
import com.kapp.trade.domain.model.TradeException;
import com.kapp.trade.domain.port.CatalogRepository;
import com.kapp.trade.domain.service.IntroOfferPolicy;
import com.kapp.trade.domain.service.OrderPricingService;
import com.kapp.trade.domain.service.PlatformChannelPolicy;
import com.kapp.trade.infrastructure.persistence.mapper.ChannelConfigMapper;
import com.kapp.trade.infrastructure.persistence.mapper.MembershipPlanMapper;
import com.kapp.trade.infrastructure.persistence.mapper.PlanChannelMappingMapper;
import com.kapp.trade.infrastructure.persistence.po.ChannelConfigPO;
import com.kapp.trade.infrastructure.persistence.po.MembershipPlanPO;
import com.kapp.trade.infrastructure.persistence.po.PlanChannelMappingPO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Handles both Admin plan/SKU management and C-end personalized catalog queries.
 */
@Service
public class CatalogAppService {

    private final MembershipPlanMapper planMapper;
    private final PlanChannelMappingMapper mappingMapper;
    private final ChannelConfigMapper channelConfigMapper;
    private final CatalogRepository catalogRepository;
    private final IntroOfferPolicy introOfferPolicy = new IntroOfferPolicy();
    private final OrderPricingService pricingService = new OrderPricingService();

    public CatalogAppService(MembershipPlanMapper planMapper,
                             PlanChannelMappingMapper mappingMapper,
                             ChannelConfigMapper channelConfigMapper,
                             CatalogRepository catalogRepository) {
        this.planMapper = planMapper;
        this.mappingMapper = mappingMapper;
        this.channelConfigMapper = channelConfigMapper;
        this.catalogRepository = catalogRepository;
    }

    public PageResult<PlanWithMappings> queryAdminPlans(String billingMode, String periodType,
                                                        String status, String keyword,
                                                        int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        int offset = (safePage - 1) * safeSize;
        List<MembershipPlanPO> rows = planMapper.queryList(billingMode, periodType, status, keyword, offset, safeSize);
        long total = planMapper.countList(billingMode, periodType, status, keyword);
        List<PlanWithMappings> enriched = rows.stream()
                .map(p -> new PlanWithMappings(p, mappingMapper.findByPlanId(p.getId())))
                .toList();
        return PageResult.of(enriched, total, safePage, safeSize);
    }

    @Transactional
    public MembershipPlanPO createPlan(PlanUpsertRequest req) {
        validatePlanRequest(req);
        if (planMapper.findByPlanCode(req.planCode().trim()) != null) {
            throw TradeException.badRequest("DUPLICATE_PLAN_CODE", "商品编码已存在: " + req.planCode());
        }
        LocalDateTime now = LocalDateTime.now();
        MembershipPlanPO plan = new MembershipPlanPO();
        plan.setPlanCode(req.planCode().trim());
        applyFields(plan, req);
        plan.setStatus(PlanStatus.ON_SALE.name());
        plan.setCreatedAt(now);
        plan.setUpdatedAt(now);
        planMapper.insert(plan);

        for (PaymentChannel channel : PaymentChannel.values()) {
            PlanChannelMappingPO mapping = new PlanChannelMappingPO();
            mapping.setPlanId(plan.getId());
            mapping.setChannel(channel.name());
            mapping.setExternalProductId(plan.getPlanCode().toLowerCase());
            mapping.setChannelPriceCents(plan.getSalePriceCents());
            mapping.setCurrency(plan.getCurrency());
            mapping.setEnabled(1);
            mapping.setCreatedAt(now);
            mapping.setUpdatedAt(now);
            mappingMapper.insert(mapping);
        }
        return plan;
    }

    @Transactional
    public MembershipPlanPO updatePlan(Long id, PlanUpsertRequest req) {
        MembershipPlanPO existing = requirePlanPO(id);
        validatePlanRequest(req);
        applyFields(existing, req);
        existing.setUpdatedAt(LocalDateTime.now());
        planMapper.update(existing);
        return planMapper.findById(id);
    }

    @Transactional
    public MembershipPlanPO updateStatus(Long id, String status) {
        requirePlanPO(id);
        try {
            PlanStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw TradeException.badRequest("INVALID_STATUS", "无效商品状态: " + status);
        }
        planMapper.updateStatus(id, status);
        return planMapper.findById(id);
    }

    public List<PlanChannelMappingPO> getChannelMappings(Long planId) {
        requirePlanPO(planId);
        return mappingMapper.findByPlanId(planId);
    }

    @Transactional
    public List<PlanChannelMappingPO> saveChannelMappings(Long planId, ChannelMappingBatchRequest req) {
        requirePlanPO(planId);
        LocalDateTime now = LocalDateTime.now();
        for (ChannelMappingItem item : req.mappings()) {
            try {
                PaymentChannel.valueOf(item.channel());
            } catch (IllegalArgumentException ex) {
                throw TradeException.badRequest("INVALID_CHANNEL", "无效渠道: " + item.channel());
            }
            PlanChannelMappingPO current = mappingMapper.findByPlanAndChannel(planId, item.channel());
            if (current == null) {
                PlanChannelMappingPO inserted = new PlanChannelMappingPO();
                inserted.setPlanId(planId);
                inserted.setChannel(item.channel());
                inserted.setExternalProductId(item.externalProductId().trim());
                inserted.setExternalBasePlanId(item.externalBasePlanId());
                inserted.setExternalOfferId(item.externalOfferId());
                inserted.setChannelPriceCents(item.channelPriceCents());
                inserted.setCurrency(item.currency() != null && !item.currency().isBlank() ? item.currency() : "CNY");
                inserted.setEnabled(item.enabled());
                inserted.setCreatedAt(now);
                inserted.setUpdatedAt(now);
                mappingMapper.insert(inserted);
            } else {
                current.setExternalProductId(item.externalProductId().trim());
                current.setExternalBasePlanId(item.externalBasePlanId());
                current.setExternalOfferId(item.externalOfferId());
                current.setChannelPriceCents(item.channelPriceCents());
                current.setCurrency(item.currency() != null && !item.currency().isBlank() ? item.currency() : "CNY");
                current.setEnabled(item.enabled());
                current.setUpdatedAt(now);
                mappingMapper.update(current);
            }
        }
        return mappingMapper.findByPlanId(planId);
    }

    public CatalogView getClientCatalog(String userId, String clientPlatform) {
        String platform = PlatformChannelPolicy.normalizePlatform(clientPlatform);
        Set<PaymentChannel> allowed = PlatformChannelPolicy.allowedChannels(platform);
        List<ChannelConfigPO> allConfigs = channelConfigMapper.findAll();

        Map<PaymentChannel, ChannelConfigPO> enabledConfigs = new EnumMap<>(PaymentChannel.class);
        List<ChannelView> channelViews = new ArrayList<>();
        for (ChannelConfigPO cfg : allConfigs) {
            PaymentChannel ch = PaymentChannel.valueOf(cfg.getChannel());
            if (allowed.contains(ch) && cfg.getEnabled() != null && cfg.getEnabled() == 1) {
                enabledConfigs.put(ch, cfg);
                channelViews.add(new ChannelView(
                        ch.name(), cfg.getDisplayName(),
                        cfg.getSupportsAutoRenew() != null && cfg.getSupportsAutoRenew() == 1,
                        cfg.getSandboxMode() != null && cfg.getSandboxMode() == 1
                ));
            }
        }

        Map<PeriodType, Boolean> usedByPeriod = new EnumMap<>(PeriodType.class);
        for (PeriodType pt : PeriodType.values()) {
            usedByPeriod.put(pt, userId != null && !userId.isBlank() && catalogRepository.hasUsedIntroOffer(userId, pt));
        }

        List<PlanView> planViews = new ArrayList<>();
        for (MembershipSku sku : catalogRepository.findOnSaleSkus()) {
            boolean usedIntro = usedByPeriod.getOrDefault(sku.getPeriodType(), false);
            boolean eligibleIntro = introOfferPolicy.isEligibleForIntroOffer(sku, usedIntro);

            List<ChannelOptionView> options = new ArrayList<>();
            for (ChannelConfigPO cfg : allConfigs) {
                PaymentChannel ch = PaymentChannel.valueOf(cfg.getChannel());
                if (!enabledConfigs.containsKey(ch)) continue;
                var mappingOpt = sku.getChannelMappings().stream().filter(m -> m.channel() == ch).findFirst();
                if (mappingOpt.isPresent() && !mappingOpt.get().enabled()) continue;

                var decision = pricingService.price(sku, ch, usedIntro);
                options.add(new ChannelOptionView(
                        ch.name(), cfg.getDisplayName(), decision.externalProductId(),
                        decision.externalBasePlanId(), decision.externalOfferId(),
                        decision.payableAmount().cents(), decision.payableAmount().currency(),
                        cfg.getSupportsAutoRenew() != null && cfg.getSupportsAutoRenew() == 1
                ));
            }

            Money displayMoney = (!sku.isAutoRenew() || eligibleIntro || sku.getRenewPrice() == null)
                    ? sku.getSalePrice() : sku.getRenewPrice();

            planViews.add(new PlanView(
                    sku.getPlanCode(), sku.getPlanName(), sku.getDescription(),
                    sku.getBillingMode().name(), sku.getPeriodType().name(), sku.getDurationDays(),
                    sku.getListPrice().cents(), displayMoney.cents(),
                    sku.getRenewPrice() != null ? sku.getRenewPrice().cents() : null,
                    displayMoney.currency(), eligibleIntro, options
            ));
        }
        return new CatalogView(platform, userId, planViews, channelViews);
    }

    public List<ChannelView> listClientChannels(String clientPlatform) {
        return getClientCatalog(null, clientPlatform).channels();
    }

    private MembershipPlanPO requirePlanPO(Long id) {
        MembershipPlanPO po = planMapper.findById(id);
        if (po == null) {
            throw TradeException.notFound("会员卡商品不存在: " + id);
        }
        return po;
    }

    private void validatePlanRequest(PlanUpsertRequest req) {
        BillingMode billingMode;
        try {
            billingMode = BillingMode.valueOf(req.billingMode());
            PeriodType.valueOf(req.periodType());
        } catch (IllegalArgumentException ex) {
            throw TradeException.badRequest("INVALID_PARAM", "计费模式或周期类型不合法");
        }
        if (billingMode == BillingMode.AUTO_RENEW && (req.renewPriceCents() == null || req.renewPriceCents() <= 0)) {
            throw TradeException.badRequest("INVALID_RENEW_PRICE", "连续包期商品必须设置大于 0 的续费价格（renewPriceCents）");
        }
    }

    private void applyFields(MembershipPlanPO plan, PlanUpsertRequest req) {
        plan.setPlanName(req.planName().trim());
        plan.setDescription(req.description());
        plan.setBillingMode(req.billingMode());
        plan.setPeriodType(req.periodType());
        plan.setDurationDays(req.durationDays());
        plan.setListPriceCents(req.listPriceCents());
        plan.setSalePriceCents(req.salePriceCents());
        plan.setRenewPriceCents(BillingMode.AUTO_RENEW.name().equals(req.billingMode()) ? req.renewPriceCents() : null);
        plan.setCurrency(req.currency() != null && !req.currency().isBlank() ? req.currency() : "CNY");
        plan.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 100);
    }
}
