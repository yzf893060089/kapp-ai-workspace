package com.kapp.trade.infrastructure.persistence.mapper;

import com.kapp.trade.infrastructure.persistence.po.UserEntitlementPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserEntitlementMapper {
    UserEntitlementPO findByUserId(@Param("userId") String userId);
    List<UserEntitlementPO> queryList(@Param("userId") String userId,
                                      @Param("status") String status,
                                      @Param("offset") int offset,
                                      @Param("pageSize") int pageSize);
    long countList(@Param("userId") String userId, @Param("status") String status);
    int insert(UserEntitlementPO entitlement);
    int update(UserEntitlementPO entitlement);
}
