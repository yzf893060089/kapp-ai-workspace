package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.PaymentTransactionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PaymentTransactionMapper {
    List<PaymentTransactionPO> findByOrderNo(@Param("orderNo") String orderNo);
    PaymentTransactionPO findLatestPayByOrderNo(@Param("orderNo") String orderNo);
    int insert(PaymentTransactionPO tx);
    int markSuccess(@Param("txNo") String txNo,
                    @Param("channelTradeNo") String channelTradeNo,
                    @Param("channelBuyerId") String channelBuyerId,
                    @Param("rawResponse") String rawResponse,
                    @Param("completedAt") LocalDateTime completedAt,
                    @Param("updatedAt") LocalDateTime updatedAt);
}
