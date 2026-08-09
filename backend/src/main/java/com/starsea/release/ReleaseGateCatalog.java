package com.starsea.release;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ReleaseGateCatalog {
    private ReleaseGateCatalog() {
    }

    public static Map<ContentTier, TierThreshold> defaults() {
        Map<ContentTier, TierThreshold> map = new EnumMap<>(ContentTier.class);
        map.put(ContentTier.P0_CORE, new TierThreshold(ContentTier.P0_CORE, 0, 0.0, 0, 0));
        map.put(ContentTier.P1_EXPANSION, new TierThreshold(ContentTier.P1_EXPANSION, 20, 0.70, 30, 50));
        map.put(ContentTier.P2_HEAVY, new TierThreshold(ContentTier.P2_HEAVY, 100, 0.85, 60, 150));
        map.put(ContentTier.P3_CAPITAL, new TierThreshold(ContentTier.P3_CAPITAL, 100, 0.90, 80, 200));
        return Map.copyOf(map);
    }

    public static List<TierThreshold> all() {
        return List.copyOf(defaults().values());
    }
}
