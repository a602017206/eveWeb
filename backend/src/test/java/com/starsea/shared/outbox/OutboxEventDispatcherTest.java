package com.starsea.shared.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 验证 Outbox 事件只有在广播成功后才能被标记为已发布。 */
class OutboxEventDispatcherTest {

    @Test
    void broadcastsUnpublishedEventBeforeMarkingItPublished() {
        var event = new OutboxEvent(UUID.randomUUID(), UUID.randomUUID(), "pilot-001", "command.accepted",
                "rules-1", "{\"destination\":\"sys-aurora\"}", Instant.parse("2026-08-04T02:00:00Z"));
        var repository = new FakeOutboxEventRepository(List.of(event));
        var broadcaster = new RecordingDomainEventBroadcaster();
        var dispatcher = new OutboxEventDispatcher(repository, broadcaster);

        dispatcher.dispatchPendingEvents();

        assertEquals(List.of(event), broadcaster.publishedEvents);
        assertEquals(List.of(event.eventId()), repository.publishedEventIds);
    }

    private static final class FakeOutboxEventRepository implements OutboxEventRepository {
        private final List<OutboxEvent> unpublishedEvents;
        private final List<UUID> publishedEventIds = new ArrayList<>();

        private FakeOutboxEventRepository(List<OutboxEvent> unpublishedEvents) {
            this.unpublishedEvents = unpublishedEvents;
        }

        @Override
        public List<OutboxEvent> findUnpublished(int limit) {
            return unpublishedEvents;
        }

        @Override
        public void markPublished(UUID eventId, Instant publishedAt) {
            publishedEventIds.add(eventId);
        }
    }

    private static final class RecordingDomainEventBroadcaster implements DomainEventBroadcaster {
        private final List<OutboxEvent> publishedEvents = new ArrayList<>();

        @Override
        public void broadcast(OutboxEvent event) {
            publishedEvents.add(event);
        }
    }
}
