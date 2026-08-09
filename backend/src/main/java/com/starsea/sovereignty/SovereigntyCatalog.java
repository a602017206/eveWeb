package com.starsea.sovereignty;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SovereigntyCatalog {
    private SovereigntyCatalog() {
    }

    public static Map<String, SystemSovereigntyProfile> p0() {
        Map<String, SystemSovereigntyProfile> map = new LinkedHashMap<>();
        map.put("sys-core-01", new SystemSovereigntyProfile("sys-core-01", "CORE_HIGH", false));
        map.put("sys-border-01", new SystemSovereigntyProfile("sys-border-01", "BORDER_HIGH", false));
        map.put("sys-low-01", new SystemSovereigntyProfile("sys-low-01", "LOW", false));
        map.put("sys-null-01", new SystemSovereigntyProfile("sys-null-01", "NULL", true));
        map.put("sys-far-01", new SystemSovereigntyProfile("sys-far-01", "FAR", true));
        map.put("wh-shallow-01", new SystemSovereigntyProfile("wh-shallow-01", "WORMHOLE", false));
        return Map.copyOf(map);
    }
}
