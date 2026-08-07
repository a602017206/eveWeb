package com.starsea.combat;

public record CombatModule(
        String moduleId,
        ModuleRole role,
        DamageType damageType,
        long damage,
        long capacitorCost,
        boolean active
) {
}
