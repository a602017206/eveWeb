package com.starsea.combat;

public record CombatLogEvent(
        String phase,
        String moduleId,
        String code,
        long amount,
        String layer,
        String detail
) {
}
