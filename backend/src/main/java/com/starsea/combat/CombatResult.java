package com.starsea.combat;

import java.util.List;

public record CombatResult(
        String commandId,
        CombatantSnapshot attacker,
        CombatantSnapshot defender,
        List<String> log,
        List<String> modulesActivated,
        List<String> loot,
        long insurancePayout,
        boolean destroyed,
        List<CombatLogEvent> events
) {
}
