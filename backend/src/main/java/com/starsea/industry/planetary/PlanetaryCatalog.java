package com.starsea.industry.planetary;

import java.util.Map;

public final class PlanetaryCatalog {
    private PlanetaryCatalog() {
    }

    public static Map<String, String> p0() {
        return Map.of(
                "ext-null-01", "mat-planetary-industrial",
                "ext-far-01", "mat-planetary-rare"
        );
    }
}
