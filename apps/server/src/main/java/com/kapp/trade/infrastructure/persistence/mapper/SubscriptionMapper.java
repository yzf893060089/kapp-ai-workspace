package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.SubscriptionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SubscriptionMapper {
    SubscriptionPO findById(@Param("id") Long id);
    SubscriptionPO findBySubscriptionNo(@Param("subscriptionNo") String subscriptionNo);
    SubscriptionPO findActiveByUserAndChannel(@Param("userId") String userId,
                                              @Param("channel") String channel,
                                              @Param("planId") Long planId);
    SubscriptionPO findActiveAutoRenewByUserAndPlan(@Param("userId") String userId,
                                                    @Param("planId") Long planId);
    List<SubscriptionPO> findByUserId(@Param("userId") String userId);
    SubscriptionPO findByChannelAgreement(@Param("channel") String channel,
                                          @Param("externalAgreementNo") String externalAgreementNo);
    List<SubscriptionPO> queryList(@Param("userId") String userId,
                                   @Param("channel") String channel,
                                   @Param("status") String status,
                                   @Param("offset") int offset,
                                   @Param("pageSize") int pageSize);
    long countList(@Param("userId") String userId,
                   @Param("channel") String channel,
                   @Param("status") String status);
    int insert(SubscriptionPO subscription);
    int updateOnRenewal(@Param("subscriptionNo") String subscriptionNo,
                        @Param("status") String status,
                        @Param("currentPeriodStart") LocalDateTime currentPeriodStart,
                        @Param("currentPeriodEnd") LocalDateTime currentPeriodEnd,
                        @Param("nextBillingAt") LocalDateTime nextBillingAt,
                        @Param("renewalCount") int renewalCount,
                        @Param("updatedAt") LocalDateTime updatedAt);
    int cancelAutoRenew(@Param("subscriptionNo") String subscriptionNo,
                        @Param("status") String status,
                        @Param("cancelReason") String cancelReason,
                        @Param("cancelledAt") LocalDateTime cancelledAt,
                        @Param("updatedAt") LocalDateTime updatedAt);
}
