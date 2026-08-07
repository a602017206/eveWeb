package com.starsea.ship;

import com.starsea.navigation.ShipClass;
import java.util.Set;

public record HullDefinition(
        String hullId,
        String nameKey,
        Civilization civilization,
        ShipClass shipClass,
        String role,
        int highSlots,
        int midSlots,
        int lowSlots,
        int rigSlots,
        int powerGrid,
        int cpu,
        long cargoCapacity,
        long mass,
        long insuranceBaseline,
        String blueprintId,
        DefenseProfile defenseProfile,
        Set<String> requiredSkills
) {
}
