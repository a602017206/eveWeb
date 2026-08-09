package com.starsea.progression;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SkillCatalog {
    private SkillCatalog() {
    }

    public static Map<String, SkillDefinition> p0() {
        Map<String, SkillDefinition> map = new LinkedHashMap<>();
        put(map, "skill.frigate.yaohuan", "SHIP", List.of(), 60);
        put(map, "skill.frigate.tiechao", "SHIP", List.of(), 60);
        put(map, "skill.frigate.wugang", "SHIP", List.of(), 60);
        put(map, "skill.frigate.lengjing", "SHIP", List.of(), 60);
        put(map, "skill.destroyer.yaohuan", "SHIP",
                List.of(new SkillPrerequisite("skill.frigate.yaohuan", 2)), 120);
        put(map, "skill.weapon.beam", "WEAPON", List.of(), 45);
        put(map, "skill.probe", "NAV", List.of(), 90);
        put(map, "skill.analysis", "NAV",
                List.of(new SkillPrerequisite("skill.probe", 2)), 90);
        put(map, "skill.industry", "INDUSTRY", List.of(), 60);
        put(map, "skill.mining", "INDUSTRY",
                List.of(new SkillPrerequisite("skill.industry", 2)), 60);
        return Map.copyOf(map);
    }

    private static void put(
            Map<String, SkillDefinition> map,
            String id,
            String cluster,
            List<SkillPrerequisite> prerequisites,
            long baseSeconds
    ) {
        map.put(id, new SkillDefinition(id, cluster, 5, prerequisites, baseSeconds));
    }

    public static Collection<SkillDefinition> all() {
        return p0().values();
    }
}
