package com.kapp.trade.domain.port;

import com.kapp.trade.domain.model.TradeOrderAggregate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TradeOrderRepository {
    Optional<TradeOrderAggregate> findByOrderNo(String orderNo);
    Optional<TradeOrderAggregate> findByIdempotencyKey(String idempotencyKey);
    TradeOrderAggregate saveNew(TradeOrderAggregate aggregate);
    boolean markPaid(TradeOrderAggregate aggregate);
    boolean markClosed(TradeOrderAggregate aggregate);
    List<TradeOrderAggregate> findExpiredPendingOrders(LocalDateTime deadline, int limit);
    List<TradeOrderAggregate> findByUser(String userId, String orderStatus, int offset, int pageSize);
    long countByUser(String userId, String orderStatus);
}
