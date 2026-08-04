package com.starsea.shared.outbox;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 将 Outbox 事件转换为前端订阅器约定的 JSON 信封并广播。 */
@Component
@Profile("db")
class WebSocketDomainEventBroadcaster implements DomainEventBroadcaster {
    private final GameEventMessageSink messageSink;

    WebSocketDomainEventBroadcaster(GameEventMessageSink messageSink) {
        this.messageSink = messageSink;
    }

    @Override
    public void broadcast(OutboxEvent event) {
        messageSink.broadcast(("""
                {"eventId":"%s","commandId":"%s","aggregateId":"%s","eventType":"%s","ruleVersion":"%s","payload":%s,"occurredAt":"%s"}
                """.formatted(event.eventId(), event.commandId(), escape(event.aggregateId()), escape(event.eventType()),
                escape(event.ruleVersion()), event.payload(), event.occurredAt())).strip());
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
