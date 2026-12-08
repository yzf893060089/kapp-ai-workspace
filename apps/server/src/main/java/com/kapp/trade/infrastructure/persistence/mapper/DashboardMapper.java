package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.DashboardPOs.*;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DashboardMapper {
    SummaryPO summaryMetrics();
    List<ChannelBreakdownPO> channelBreakdown();
    List<PlanBreakdownPO> planBreakdown();
}
