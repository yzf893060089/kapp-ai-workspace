package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.TradeOrderPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TradeOrderMapper {
    TradeOrderPO findByOrderNo(@Param("orderNo") String orderNo);
    TradeOrderPO findByIdempotencyKey(@Param("idempotencyKey") String idempotencyKey);
    List<TradeOrderPO> queryList(@Param("orderNo") String orderNo,
                                 @Param("userId") String userId,
                                 @Param("channel") String channel,
                                 @Param("orderStatus") String orderStatus,
                                 @Param("billingMode") String billingMode,
                                 @Param("offset") int offset,
                                 @Param("pageSize") int pageSize);
    long countList(@Param("orderNo") String orderNo,
                   @Param("userId") String userId,
                   @Param("channel") String channel,
                   @Param("orderStatus") String orderStatus,
                   @Param("billingMode") String billingMode);
    int insert(TradeOrderPO order);
    int markPaid(@Param("orderNo") String orderNo,
                 @Param("channelTradeNo") String channelTradeNo,
                 @Param("subscriptionId") Long subscriptionId,
                 @Param("paidAt") LocalDateTime paidAt,
                 @Param("updatedAt") LocalDateTime updatedAt);
    int markClosed(@Param("orderNo") String orderNo,
                   @Param("closedAt") LocalDateTime closedAt,
                   @Param("updatedAt") LocalDateTime updatedAt);
    int updateRefundStatus(@Param("orderNo") String orderNo,
                           @Param("orderStatus") String orderStatus,
                           @Param("updatedAt") LocalDateTime updatedAt);
    List<TradeOrderPO> findExpiredPendingOrders(@Param("deadline") LocalDateTime deadline,
                                                @Param("limit") int limit);
}
