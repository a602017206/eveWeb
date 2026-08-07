package com.starsea.ship;

/** 三层防护与四伤害抗性；数值为 0–1 减伤比例。 */
public record DefenseProfile(
        long shieldHp,
        long armorHp,
        long structureHp,
        double emResist,
        double thermalResist,
        double kineticResist,
        double explosiveResist
) {
}
