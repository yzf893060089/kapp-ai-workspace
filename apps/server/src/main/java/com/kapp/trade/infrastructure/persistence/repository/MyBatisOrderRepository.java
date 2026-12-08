package com.kapp.trade.infrastructure.persistence.repository;

import com.kapp.trade.domain.enums.BillingMode;
import com.kapp.trade.domain.enums.OrderStatus;
import com.kapp.trade.domain.enums.OrderType;
import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.enums.PeriodType;
import com.kapp.trade.domain.model.Money;
import com.kapp.trade.domain.model.TradeOrderAggregate;
import com.kapp.trade.domain.port.TradeOrderRepository;
import com.kapp.trade.infrastructure.persistence.mapper.TradeOrderMapper;
import com.kapp.trade.infrastructure.persistence.po.TradeOrderPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class MyBatisOrderRepository implements TradeOrderRepository {

    private final TradeOrderMapper orderMapper;

    public MyBatisOrderRepository(TradeOrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    @Override
    public Optional<TradeOrderAggregate> findByOrderNo(String orderNo) {
        return Optional.ofNullable(orderMapper.findByOrderNo(orderNo)).map(this::toDomain);
    }

    @Override
    public Optional<TradeOrderAggregate> findByIdempotencyKey(String idempotencyKey) {
        return Optional.ofNullable(orderMapper.findByIdempotencyKey(idempotencyKey)).map(this::toDomain);
    }

    @Override
    public TradeOrderAggregate saveNew(TradeOrderAggregate agg) {
        TradeOrderPO po = toPO(agg);
        orderMapper.insert(po);
        return toDomain(orderMapper.findByOrderNo(agg.getOrderNo()));
    }

    @Override
    public boolean markPaid(TradeOrderAggregate agg) {
        return orderMapper.markPaid(
                agg.getOrderNo(), agg.getChannelTradeNo(), agg.getSubscriptionId(),
                agg.getPaidAt(), agg.getUpdatedAt()
        ) > 0;
    }

    @Override
    public boolean markClosed(TradeOrderAggregate agg) {
        return orderMapper.markClosed(agg.getOrderNo(), agg.getClosedAt(), agg.getUpdatedAt()) > 0;
    }

    @Override
    public List<TradeOrderAggregate> findExpiredPendingOrders(LocalDateTime deadline, int limit) {
        return orderMapper.findExpiredPendingOrders(deadline, limit).stream().map(this::toDomain).toList();
    }

    @Override
    public List<TradeOrderAggregate> findByUser(String userId, String orderStatus, int offset, int pageSize) {
        return orderMapper.queryList(null, userId, null, orderStatus, null, offset, pageSize)
                .stream().map(this::toDomain).toList();
    }

    @Override
    public long countByUser(String userId, String orderStatus) {
        return orderMapper.countList(null, userId, null, orderStatus, null);
    }

    private TradeOrderAggregate toDomain(TradeOrderPO e) {
        return TradeOrderAggregate.reconstitute(
                e.getId(), e.getOrderNo(), e.getUserId(), e.getUserNickname(),
                e.getPlanId(), e.getPlanCode(), e.getPlanName(),
                BillingMode.valueOf(e.getBillingMode()), PeriodType.valueOf(e.getPeriodType()), e.getDurationDays(),
                OrderType.valueOf(e.getOrderType()), e.getSubscriptionId(), PaymentChannel.valueOf(e.getChannel()),
                Money.ofCents(e.getAmountCents(), e.getCurrency()), OrderStatus.valueOf(e.getOrderStatus()),
                e.getChannelTradeNo(), e.getIdempotencyKey(), e.getPaidAt(), e.getExpireAt(),
                e.getClosedAt(), e.getRemark(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    private TradeOrderPO toPO(TradeOrderAggregate a) {
        TradeOrderPO e = new TradeOrderPO();
        e.setId(a.getId());
        e.setOrderNo(a.getOrderNo());
        e.setUserId(a.getUserId());
        e.setUserNickname(a.getUserNickname());
        e.setPlanId(a.getPlanId());
        e.setPlanCode(a.getPlanCode());
        e.setPlanName(a.getPlanName());
        e.setBillingMode(a.getBillingMode().name());
        e.setPeriodType(a.getPeriodType().name());
        e.setDurationDays(a.getDurationDays());
        e.setOrderType(a.getOrderType().name());
        e.setSubscriptionId(a.getSubscriptionId());
        e.setChannel(a.getChannel().name());
        e.setAmountCents(a.getAmount().cents());
        e.setCurrency(a.getAmount().currency());
        e.setOrderStatus(a.getStatus().name());
        e.setChannelTradeNo(a.getChannelTradeNo());
        e.setIdempotencyKey(a.getIdempotencyKey());
        e.setPaidAt(a.getPaidAt());
        e.setExpireAt(a.getExpireAt());
        e.setClosedAt(a.getClosedAt());
        e.setRemark(a.getRemark());
        e.setCreatedAt(a.getCreatedAt());
        e.setUpdatedAt(a.getUpdatedAt());
        return e;
    }
}
