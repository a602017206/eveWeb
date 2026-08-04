package com.starsea.shared.outbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** 已持久化 Outbox 事件的读取和确认端口。 */
interface OutboxEventRepository {
    List<OutboxEvent> findUnpublished(int limit);

    void markPublished(UUID eventId, Instant publishedAt);
}
