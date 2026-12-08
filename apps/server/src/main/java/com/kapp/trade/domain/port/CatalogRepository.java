package com.kapp.trade.domain.port;

import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.model.MembershipSku;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CatalogRepository {
    List<MembershipSku> findOnSaleSkus();
    Optional<MembershipSku> findByPlanCode(String planCode);
    Optional<MembershipSku> findByPlanId(Long planId);
    boolean hasUsedIntroOffer(String userId, PeriodType periodType);
    void recordIntroOfferUsage(String userId, PeriodType periodType, String planCode, String orderNo, LocalDateTime usedAt);
}
