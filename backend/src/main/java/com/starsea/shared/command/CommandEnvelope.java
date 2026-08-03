package com.starsea.shared.command;

import java.util.UUID;

public record CommandEnvelope(
        String playerId,
        UUID commandId,
        long expectedVersion,
        String ruleVersion,
        String commandType,
        String payload) {
}
