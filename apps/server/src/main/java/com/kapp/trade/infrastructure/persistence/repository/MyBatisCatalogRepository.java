package com.kapp.trade.infrastructure.persistence.repository;

import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.enums.PlanStatus;
import com.kapp.trade.domain.model.MembershipSku;
import com.kapp.trade.domain.model.Money;
import com.kapp.trade.domain.port.CatalogRepository;
import com.kapp.trade.infrastructure.persistence.mapper.IntroOfferUsageMapper;
import com.kapp.trade.infrastructure.persistence.mapper.MembershipPlanMapper;
import com.kapp.trade.infrastructure.persistence.mapper.PlanChannelMappingMapper;
import com.kapp.trade.infrastructure.persistence.po.MembershipPlanPO;
import com.kapp.trade.infrastructure.persistence.po.PlanChannelMappingPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class MyBatisCatalogRepository implements CatalogRepository {

    private final MembershipPlanMapper planMapper;
    private final PlanChannelMappingMapper mappingMapper;
    private final IntroOfferUsageMapper introOfferMapper;

    public MyBatisCatalogRepository(MembershipPlanMapper planMapper,
                                    PlanChannelMappingMapper mappingMapper,
                                    IntroOfferUsageMapper introOfferMapper) {
        this.planMapper = planMapper;
        this.mappingMapper = mappingMapper;
        this.introOfferMapper = introOfferMapper;
    }

    @Override
    public List<MembershipSku> findOnSaleSkus() {
        return planMapper.queryList(null, null, PlanStatus.ON_SALE.name(), null, 0, 100)
                .stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<MembershipSku> findByPlanCode(String planCode) {
        return Optional.ofNullable(planMapper.findByPlanCode(planCode)).map(this::toDomain);
    }

    @Override
    public Optional<MembershipSku> findByPlanId(Long planId) {
        return Optional.ofNullable(planMapper.findById(planId)).map(this::toDomain);
    }

    @Override
    public boolean hasUsedIntroOffer(String userId, PeriodType periodType) {
        if (userId == null || userId.isBlank() || periodType == null) {
            return false;
        }
        return introOfferMapper.countByUserAndPeriod(userId.trim(), periodType.name()) > 0;
    }

    @Override
    public void recordIntroOfferUsage(String userId, PeriodType periodType, String planCode,
                                      String orderNo, LocalDateTime usedAt) {
        if (!hasUsedIntroOffer(userId, periodType)) {
            introOfferMapper.insert(userId.trim(), periodType.name(), planCode, orderNo, usedAt);
        }
    }

    private MembershipSku toDomain(MembershipPlanPO p) {
        String currency = p.getCurrency() != null ? p.getCurrency() : "CNY";
        List<PlanChannelMappingPO> mappings = mappingMapper.findByPlanId(p.getId());
        List<MembershipSku.ChannelSkuMapping> domainMappings = mappings.stream()
                .map(m -> new MembershipSku.ChannelSkuMapping(
                        PaymentChannel.valueOf(m.getChannel()),
                        m.getExternalProductId(),
                        m.getExternalBasePlanId(),
                        m.getExternalOfferId(),
                        Money.ofCents(m.getChannelPriceCents(), m.getCurrency() != null ? m.getCurrency() : currency),
                        m.getEnabled() != null && m.getEnabled() == 1
                ))
                .toList();
        return new MembershipSku(
                p.getId(), p.getPlanCode(), p.getPlanName(), p.getDescription(),
                BillingMode.valueOf(p.getBillingMode()), PeriodType.valueOf(p.getPeriodType()), p.getDurationDays(),
                Money.ofCents(p.getListPriceCents(), currency),
                Money.ofCents(p.getSalePriceCents(), currency),
                p.getRenewPriceCents() != null ? Money.ofCents(p.getRenewPriceCents(), currency) : null,
                PlanStatus.valueOf(p.getStatus()), p.getSortOrder() != null ? p.getSortOrder() : 0, domainMappings
        );
    }
}
