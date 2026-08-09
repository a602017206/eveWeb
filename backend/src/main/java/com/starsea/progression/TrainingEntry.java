package com.starsea.progression;

import java.time.Instant;

public record TrainingEntry(
        String entryId,
        String pilotId,
        String skillId,
        int targetLevel,
        int trainedLevel,
        Instant startedAt,
        Instant finishesAt,
        String commandId,
        boolean completed
) {
}
