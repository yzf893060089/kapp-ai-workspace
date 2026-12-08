package com.kapp.trade.domain.port;

import com.kapp.trade.domain.model.UserEntitlementAggregate;

import java.util.Optional;

public interface EntitlementRepository {
    Optional<UserEntitlementAggregate> findByUserId(String userId);
    UserEntitlementAggregate save(UserEntitlementAggregate aggregate);
}
