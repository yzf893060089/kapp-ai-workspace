package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.ChannelWebhookLogPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChannelWebhookLogMapper {
    ChannelWebhookLogPO findById(@Param("id") Long id);
    ChannelWebhookLogPO findByChannelAndEventId(@Param("channel") String channel, @Param("eventId") String eventId);
    List<ChannelWebhookLogPO> queryList(@Param("channel") String channel,
                                        @Param("processStatus") String processStatus,
                                        @Param("orderNo") String orderNo,
                                        @Param("offset") int offset,
                                        @Param("pageSize") int pageSize);
    long countList(@Param("channel") String channel,
                   @Param("processStatus") String processStatus,
                   @Param("orderNo") String orderNo);
    int insert(ChannelWebhookLogPO log);
    int updateProcessResult(ChannelWebhookLogPO log);
}
