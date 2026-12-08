package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.RefundOrderPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RefundOrderMapper {
    RefundOrderPO findByRefundNo(@Param("refundNo") String refundNo);
    List<RefundOrderPO> findByOrderNo(@Param("orderNo") String orderNo);
    Long sumSuccessAmountByOrderNo(@Param("orderNo") String orderNo);
    List<RefundOrderPO> queryList(@Param("orderNo") String orderNo,
                                  @Param("channel") String channel,
                                  @Param("refundStatus") String refundStatus,
                                  @Param("offset") int offset,
                                  @Param("pageSize") int pageSize);
    long countList(@Param("orderNo") String orderNo,
                   @Param("channel") String channel,
                   @Param("refundStatus") String refundStatus);
    int insert(RefundOrderPO refundOrder);
    int updateResult(RefundOrderPO refundOrder);
}
