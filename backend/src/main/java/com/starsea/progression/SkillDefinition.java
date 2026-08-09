package com.starsea.progression;

import java.util.List;

public record SkillDefinition(
        String skillId,
        String cluster,
        int maxLevel,
        List<SkillPrerequisite> prerequisites,
        long baseSecondsPerLevel
) {
}
