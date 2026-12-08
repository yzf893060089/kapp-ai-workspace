package com.kapp.trade.infrastructure.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kapp.trade.domain.model.TradeDomainEvents.DomainEvent;
import com.kapp.trade.domain.port.DomainEventPublisher;
import com.kapp.trade.infrastructure.persistence.mapper.TradeEventOutboxMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Transactional Outbox publisher: persists domain events atomically in tc_trade_event_outbox.
 */
@Component
public class OutboxEventPublisher implements DomainEventPublisher {

    private final TradeEventOutboxMapper outboxMapper;
    private final ApplicationEventPublisher springPublisher;
    private final ObjectMapper objectMapper;

    public OutboxEventPublisher(TradeEventOutboxMapper outboxMapper,
                                ApplicationEventPublisher springPublisher,
                                ObjectMapper objectMapper) {
        this.outboxMapper = outboxMapper;
        this.springPublisher = springPublisher;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishAll(List<DomainEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }
        for (DomainEvent event : events) {
            String json;
            try {
                json = objectMapper.writeValueAsString(event);
            } catch (Exception ex) {
                json = "{\"eventType\":\"" + event.eventType() + "\",\"aggregateId\":\"" + event.aggregateId() + "\"}";
            }
            outboxMapper.insert(
                    event.eventId(),
                    event.aggregateType(),
                    event.aggregateId(),
                    event.eventType(),
                    json,
                    "PENDING",
                    event.occurredAt() != null ? event.occurredAt() : LocalDateTime.now()
            );
            springPublisher.publishEvent(event);
        }
    }
}
