package com.kapp.trade.domain.port;

import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.model.SubscriptionAggregate;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository {
    Optional<SubscriptionAggregate> findById(Long id);
    Optional<SubscriptionAggregate> findBySubscriptionNo(String subscriptionNo);
    Optional<SubscriptionAggregate> findActiveByUserAndChannelAndPlan(String userId, PaymentChannel channel, Long planId);
    Optional<SubscriptionAggregate> findActiveAutoRenewForUserAndPlan(String userId, Long planId);
    Optional<SubscriptionAggregate> findByChannelAgreement(PaymentChannel channel, String externalAgreementNo);
    List<SubscriptionAggregate> findByUserId(String userId);
    SubscriptionAggregate saveNew(SubscriptionAggregate aggregate);
    void saveRenewal(SubscriptionAggregate aggregate);
    void saveCancellation(SubscriptionAggregate aggregate);
}
