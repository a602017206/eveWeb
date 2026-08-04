package com.starsea.shared.command;

import com.starsea.shared.outbox.OutboxEvent;
import java.time.Instant;

/** outbox_event 表行，payload 保留原始 JSON，发布器不重新计算领域结果。 */
record OutboxEventRow(String eventId, String commandId, String aggregateId, String eventType, String ruleVersion,
                      String payload, Instant occurredAt) {

    static OutboxEventRow from(OutboxEvent event) {
        return new OutboxEventRow(event.eventId().toString(), event.commandId().toString(), event.aggregateId(),
                event.eventType(), event.ruleVersion(), event.payload(), event.occurredAt());
    }
}
