package com.starsea.exploration.wormhole;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WormholeCatalog {
    private WormholeCatalog() {
    }

    public static Map<String, WormholeSystem> p0() {
        Map<String, WormholeSystem> map = new LinkedHashMap<>();
        for (int i = 1; i <= 4; i++) {
            put(map, "wh-shallow-" + String.format("%02d", i), WormholeLayer.SHALLOW);
        }
        for (int i = 1; i <= 3; i++) {
            put(map, "wh-mid-" + String.format("%02d", i), WormholeLayer.MID);
        }
        for (int i = 1; i <= 3; i++) {
            put(map, "wh-deep-" + String.format("%02d", i), WormholeLayer.DEEP);
        }
        return Map.copyOf(map);
    }

    public static List<String> knownAnchorSystems() {
        List<String> known = new ArrayList<>();
        known.add("sys-core-01");
        known.add("sys-core-02");
        known.add("sys-border-01");
        known.add("sys-border-02");
        known.add("sys-null-01");
        known.add("sys-null-02");
        known.add("sys-low-01");
        known.add("sys-trade-01");
        return List.copyOf(known);
    }

    private static void put(Map<String, WormholeSystem> map, String id, WormholeLayer layer) {
        map.put(id, new WormholeSystem(id, layer, "universe.wormhole." + id, false));
    }
}
