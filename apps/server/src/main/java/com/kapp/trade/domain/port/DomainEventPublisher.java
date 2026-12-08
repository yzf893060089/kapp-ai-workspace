package com.kapp.trade.domain.port;

import com.kapp.trade.domain.model.TradeDomainEvents.DomainEvent;

import java.util.List;

public interface DomainEventPublisher {
    void publishAll(List<DomainEvent> events);
}
