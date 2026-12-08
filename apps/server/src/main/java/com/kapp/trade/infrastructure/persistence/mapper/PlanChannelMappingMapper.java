package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.PlanChannelMappingPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlanChannelMappingMapper {
    List<PlanChannelMappingPO> findByPlanId(@Param("planId") Long planId);
    PlanChannelMappingPO findByPlanAndChannel(@Param("planId") Long planId, @Param("channel") String channel);
    int insert(PlanChannelMappingPO mapping);
    int update(PlanChannelMappingPO mapping);
}
