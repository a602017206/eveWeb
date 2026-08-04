package com.starsea.shared.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** WebSocket 适配器必须输出与前端 DomainEvent 订阅器一致的事件信封。 */
class WebSocketDomainEventBroadcasterTest {

    @Test
    void serializesOutboxEventAsClientDomainEventEnvelope() {
        var sink = new RecordingGameEventMessageSink();
        var event = new OutboxEvent(UUID.fromString("aa411111-1111-1111-1111-111111111111"),
                UUID.fromString("bb422222-2222-2222-2222-222222222222"), "pilot-001", "command.accepted",
                "rules-1", "{\"destination\":\"sys-aurora\"}", Instant.parse("2026-08-04T02:00:00Z"));
        var broadcaster = new WebSocketDomainEventBroadcaster(sink);

        broadcaster.broadcast(event);

        assertEquals(List.of("""
                {"eventId":"aa411111-1111-1111-1111-111111111111","commandId":"bb422222-2222-2222-2222-222222222222","aggregateId":"pilot-001","eventType":"command.accepted","ruleVersion":"rules-1","payload":{"destination":"sys-aurora"},"occurredAt":"2026-08-04T02:00:00Z"}
                """.strip()), sink.messages);
    }

    private static final class RecordingGameEventMessageSink implements GameEventMessageSink {
        private final List<String> messages = new ArrayList<>();

        @Override
        public void broadcast(String message) {
            messages.add(message);
        }
    }
}
