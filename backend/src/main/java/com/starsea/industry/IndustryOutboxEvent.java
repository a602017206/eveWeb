package com.starsea.industry;

public record IndustryOutboxEvent(
        String eventId,
        String commandId,
        String aggregateId,
        String eventType,
        String payload
) {
}
