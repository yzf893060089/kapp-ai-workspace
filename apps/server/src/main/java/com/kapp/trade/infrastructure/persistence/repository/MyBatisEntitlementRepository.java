package com.kapp.trade.infrastructure.persistence.repository;

import com.kapp.trade.domain.enums.EntitlementStatus;
import com.kapp.trade.domain.model.UserEntitlementAggregate;
import com.kapp.trade.domain.port.EntitlementRepository;
import com.kapp.trade.infrastructure.persistence.mapper.UserEntitlementMapper;
import com.kapp.trade.infrastructure.persistence.po.UserEntitlementPO;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class MyBatisEntitlementRepository implements EntitlementRepository {

    private final UserEntitlementMapper entitlementMapper;

    public MyBatisEntitlementRepository(UserEntitlementMapper entitlementMapper) {
        this.entitlementMapper = entitlementMapper;
    }

    @Override
    public Optional<UserEntitlementAggregate> findByUserId(String userId) {
        return Optional.ofNullable(entitlementMapper.findByUserId(userId)).map(this::toDomain);
    }

    @Override
    public UserEntitlementAggregate save(UserEntitlementAggregate agg) {
        UserEntitlementPO e = new UserEntitlementPO();
        e.setId(agg.getId());
        e.setUserId(agg.getUserId());
        e.setVipLevel(agg.getVipLevel());
        e.setStatus(agg.getStatus().name());
        e.setEffectiveStartAt(agg.getEffectiveStartAt());
        e.setEffectiveEndAt(agg.getEffectiveEndAt());
        e.setTotalDaysGranted(agg.getTotalDaysGranted());
        e.setLastOrderNo(agg.getLastOrderNo());
        e.setCreatedAt(agg.getCreatedAt());
        e.setUpdatedAt(agg.getUpdatedAt());
        if (agg.isNewlyCreated()) {
            entitlementMapper.insert(e);
        } else {
            entitlementMapper.update(e);
        }
        return toDomain(entitlementMapper.findByUserId(agg.getUserId()));
    }

    private UserEntitlementAggregate toDomain(UserEntitlementPO e) {
        return UserEntitlementAggregate.reconstitute(
                e.getId(), e.getUserId(), e.getVipLevel(), EntitlementStatus.valueOf(e.getStatus()),
                e.getEffectiveStartAt(), e.getEffectiveEndAt(),
                e.getTotalDaysGranted() != null ? e.getTotalDaysGranted() : 0,
                e.getLastOrderNo(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }
}
