package com.starsea.combat;

import java.util.List;

public record CombatCommand(
        String commandId,
        long seed,
        Combatant attacker,
        Combatant defender,
        CombatRange range,
        CombatIntent intent,
        List<CombatModule> attackerModules,
        List<CombatModule> defenderModules
) {
}
