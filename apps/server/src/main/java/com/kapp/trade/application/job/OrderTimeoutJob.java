package com.kapp.trade.application.job;

import com.kapp.trade.domain.model.TradeOrderAggregate;
import com.kapp.trade.domain.port.DomainEventPublisher;
import com.kapp.trade.domain.port.PaymentRouterPort;
import com.kapp.trade.domain.port.TradeOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Periodically closes expired PENDING_PAY orders via ThirdPartyPaymentPort ACL.
 */
@Component
public class OrderTimeoutJob {

    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutJob.class);

    private final TradeOrderRepository orderRepository;
    private final PaymentRouterPort paymentRouter;
    private final DomainEventPublisher eventPublisher;

    public OrderTimeoutJob(TradeOrderRepository orderRepository,
                           PaymentRouterPort paymentRouter,
                           DomainEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.paymentRouter = paymentRouter;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedDelayString = "${trade.scheduler.order-timeout-ms:60000}")
    @Transactional
    public int closeExpiredOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<TradeOrderAggregate> expired = orderRepository.findExpiredPendingOrders(now, 50);
        int closedCount = 0;
        for (TradeOrderAggregate order : expired) {
            if (order.closeIfExpired(now) && orderRepository.markClosed(order)) {
                paymentRouter.route(order.getChannel()).closeOrder(order.getOrderNo());
                eventPublisher.publishAll(order.pullDomainEvents());
                closedCount++;
            }
        }
        if (closedCount > 0) {
            log.info("Closed {} expired PENDING_PAY orders", closedCount);
        }
        return closedCount;
    }
}
