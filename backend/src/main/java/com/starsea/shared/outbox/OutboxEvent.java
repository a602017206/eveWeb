package com.starsea.shared.outbox;

import java.time.Instant;
import java.util.UUID;

public record OutboxEvent(UUID eventId, UUID commandId, String aggregateId, String eventType,
                          String ruleVersion, String payload, Instant occurredAt) {
}
