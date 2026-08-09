package com.starsea.exploration.wormhole;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PirateCatalog {
    private PirateCatalog() {
    }

    public static Map<String, PirateBossDefinition> p0() {
        Map<String, PirateBossDefinition> map = new LinkedHashMap<>();
        map.put("npc-pirate-boss-yaohuan-tiechao", new PirateBossDefinition(
                "npc-pirate-boss-yaohuan-tiechao",
                "bp-hull-pirate-hybrid-yt-01",
                "part-pirate-hybrid-core",
                "hull-pirate-hybrid-yt-01",
                Set.of("skill.frigate.yaohuan.3", "skill.frigate.tiechao.3"),
                List.of(
                        new PirateBuildInput("bp-hull-pirate-hybrid-yt-01", 1),
                        new PirateBuildInput("part-pirate-hybrid-core", 1),
                        new PirateBuildInput("mat-electronics-t1", 40)
                )
        ));
        return Map.copyOf(map);
    }
}
