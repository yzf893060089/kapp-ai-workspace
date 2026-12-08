package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.MembershipPlanPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MembershipPlanMapper {
    MembershipPlanPO findById(@Param("id") Long id);
    MembershipPlanPO findByPlanCode(@Param("planCode") String planCode);
    List<MembershipPlanPO> queryList(@Param("billingMode") String billingMode,
                                     @Param("periodType") String periodType,
                                     @Param("status") String status,
                                     @Param("keyword") String keyword,
                                     @Param("offset") int offset,
                                     @Param("pageSize") int pageSize);
    long countList(@Param("billingMode") String billingMode,
                   @Param("periodType") String periodType,
                   @Param("status") String status,
                   @Param("keyword") String keyword);
    int insert(MembershipPlanPO plan);
    int update(MembershipPlanPO plan);
    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
