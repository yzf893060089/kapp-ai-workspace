package com.kapp.trade.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface IntroOfferUsageMapper {
    int countByUserAndPeriod(@Param("userId") String userId, @Param("periodType") String periodType);

    int insert(@Param("userId") String userId,
               @Param("periodType") String periodType,
               @Param("planCode") String planCode,
               @Param("orderNo") String orderNo,
               @Param("usedAt") LocalDateTime usedAt);
}
