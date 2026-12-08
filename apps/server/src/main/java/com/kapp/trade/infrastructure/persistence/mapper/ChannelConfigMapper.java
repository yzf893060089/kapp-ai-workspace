package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.ChannelConfigPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChannelConfigMapper {
    List<ChannelConfigPO> findAll();
    ChannelConfigPO findByChannel(@Param("channel") String channel);
    int update(ChannelConfigPO config);
}
