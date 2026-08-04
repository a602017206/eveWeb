package com.starsea.shared.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * WebSocket 适配器接入前的可观测广播端点。
 *
 * <p>它只记录 eventId 和类型，不记录 payload，避免将玩家意图或隐藏信息写入应用日志。</p>
 */
@Component
@Profile("db")
class LoggingDomainEventBroadcaster implements DomainEventBroadcaster {
    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingDomainEventBroadcaster.class);

    @Override
    public void broadcast(OutboxEvent event) {
        LOGGER.info("outbox event ready for delivery: eventId={}, eventType={}", event.eventId(), event.eventType());
    }
}
