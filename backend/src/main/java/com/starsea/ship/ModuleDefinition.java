package com.starsea.ship;

import java.util.Set;

public record ModuleDefinition(
        String moduleId,
        String nameKey,
        SlotType slotType,
        int powerGrid,
        int cpu,
        String blueprintId,
        DefenseProfile defenseProfile,
        Set<String> requiredSkills
) {
}
