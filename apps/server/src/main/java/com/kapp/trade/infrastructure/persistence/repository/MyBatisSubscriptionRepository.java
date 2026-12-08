package com.kapp.trade.infrastructure.persistence.repository;

import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.enums.SubscriptionStatus;
import com.kapp.trade.domain.model.Money;
import com.kapp.trade.domain.model.SubscriptionAggregate;
import com.kapp.trade.domain.port.SubscriptionRepository;
import com.kapp.trade.infrastructure.persistence.mapper.SubscriptionMapper;
import com.kapp.trade.infrastructure.persistence.po.SubscriptionPO;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MyBatisSubscriptionRepository implements SubscriptionRepository {

    private final SubscriptionMapper subscriptionMapper;

    public MyBatisSubscriptionRepository(SubscriptionMapper subscriptionMapper) {
        this.subscriptionMapper = subscriptionMapper;
    }

    @Override
    public Optional<SubscriptionAggregate> findById(Long id) {
        return Optional.ofNullable(subscriptionMapper.findById(id)).map(this::toDomain);
    }

    @Override
    public Optional<SubscriptionAggregate> findBySubscriptionNo(String subscriptionNo) {
        return Optional.ofNullable(subscriptionMapper.findBySubscriptionNo(subscriptionNo)).map(this::toDomain);
    }

    @Override
    public Optional<SubscriptionAggregate> findActiveByUserAndChannelAndPlan(String userId, PaymentChannel channel, Long planId) {
        return Optional.ofNullable(subscriptionMapper.findActiveByUserAndChannel(userId, channel.name(), planId))
                .map(this::toDomain);
    }

    @Override
    public Optional<SubscriptionAggregate> findActiveAutoRenewForUserAndPlan(String userId, Long planId) {
        return Optional.ofNullable(subscriptionMapper.findActiveAutoRenewByUserAndPlan(userId, planId))
                .map(this::toDomain);
    }

    @Override
    public Optional<SubscriptionAggregate> findByChannelAgreement(PaymentChannel channel, String externalAgreementNo) {
        return Optional.ofNullable(subscriptionMapper.findByChannelAgreement(channel.name(), externalAgreementNo))
                .map(this::toDomain);
    }

    @Override
    public List<SubscriptionAggregate> findByUserId(String userId) {
        return subscriptionMapper.findByUserId(userId).stream().map(this::toDomain).toList();
    }

    @Override
    public SubscriptionAggregate saveNew(SubscriptionAggregate agg) {
        SubscriptionPO po = toPO(agg);
        subscriptionMapper.insert(po);
        agg.assignId(po.getId());
        return agg;
    }

    @Override
    public void saveRenewal(SubscriptionAggregate agg) {
        subscriptionMapper.updateOnRenewal(
                agg.getSubscriptionNo(), agg.getStatus().name(),
                agg.getCurrentPeriodStart(), agg.getCurrentPeriodEnd(), agg.getNextBillingAt(),
                agg.getRenewalCount(), agg.getUpdatedAt()
        );
    }

    @Override
    public void saveCancellation(SubscriptionAggregate agg) {
        subscriptionMapper.cancelAutoRenew(
                agg.getSubscriptionNo(), agg.getStatus().name(),
                agg.getCancelReason(), agg.getCancelledAt(), agg.getUpdatedAt()
        );
    }

    private SubscriptionAggregate toDomain(SubscriptionPO e) {
        return SubscriptionAggregate.reconstitute(
                e.getId(), e.getSubscriptionNo(), e.getUserId(), e.getPlanId(), e.getPlanCode(),
                e.getPlanName(), PeriodType.valueOf(e.getPeriodType()), PaymentChannel.valueOf(e.getChannel()),
                e.getExternalAgreementNo(), SubscriptionStatus.valueOf(e.getStatus()),
                e.getAutoRenewEnabled() != null && e.getAutoRenewEnabled() == 1,
                e.getCurrentPeriodStart(), e.getCurrentPeriodEnd(), e.getNextBillingAt(),
                Money.ofCents(e.getRenewPriceCents(), e.getCurrency()),
                e.getRenewalCount() != null ? e.getRenewalCount() : 0,
                e.getCancelReason(), e.getCancelledAt(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    private SubscriptionPO toPO(SubscriptionAggregate a) {
        SubscriptionPO e = new SubscriptionPO();
        e.setId(a.getId());
        e.setSubscriptionNo(a.getSubscriptionNo());
        e.setUserId(a.getUserId());
        e.setPlanId(a.getPlanId());
        e.setPlanCode(a.getPlanCode());
        e.setPlanName(a.getPlanName());
        e.setPeriodType(a.getPeriodType().name());
        e.setChannel(a.getChannel().name());
        e.setExternalAgreementNo(a.getExternalAgreementNo());
        e.setStatus(a.getStatus().name());
        e.setAutoRenewEnabled(a.isAutoRenewEnabled() ? 1 : 0);
        e.setCurrentPeriodStart(a.getCurrentPeriodStart());
        e.setCurrentPeriodEnd(a.getCurrentPeriodEnd());
        e.setNextBillingAt(a.getNextBillingAt());
        e.setRenewPriceCents(a.getRenewPrice().cents());
        e.setCurrency(a.getRenewPrice().currency());
        e.setRenewalCount(a.getRenewalCount());
        e.setCancelReason(a.getCancelReason());
        e.setCancelledAt(a.getCancelledAt());
        e.setCreatedAt(a.getCreatedAt());
        e.setUpdatedAt(a.getUpdatedAt());
        return e;
    }
}
