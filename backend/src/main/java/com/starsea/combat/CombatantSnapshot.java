package com.starsea.combat;

public record CombatantSnapshot(
        String id,
        long capacitor,
        int heat,
        int evacuateProgress,
        long shieldHp,
        long armorHp,
        long structureHp
) {
    boolean destroyed() {
        return structureHp <= 0;
    }
}
