package com.kapp.trade.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface TradeEventOutboxMapper {
    int insert(@Param("eventId") String eventId,
               @Param("aggregateType") String aggregateType,
               @Param("aggregateId") String aggregateId,
               @Param("eventType") String eventType,
               @Param("payload") String payload,
               @Param("status") String status,
               @Param("createdAt") LocalDateTime createdAt);

    long countByAggregateId(@Param("aggregateId") String aggregateId);
}
