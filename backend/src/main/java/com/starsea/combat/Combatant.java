package com.starsea.combat;

import com.starsea.ship.DefenseProfile;
import java.util.List;

public record Combatant(
        String id,
        String hullId,
        long capacitor,
        long capacitorMax,
        int heat,
        int evacuateProgress,
        long shieldHp,
        long armorHp,
        long structureHp,
        DefenseProfile defenseProfile,
        long insuranceBaseline,
        List<String> cargoItemIds
) {
}
