package com.starsea.industry.t3;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class T3Catalog {
    private T3Catalog() {
    }

    public static Map<String, T3Recipe> p0() {
        return Map.of(
                "bp-hull-t3-cruiser-core",
                new T3Recipe(
                        "bp-hull-t3-cruiser-core",
                        "hull-t3-cruiser-yaohuan-01",
                        2,
                        3,
                        30,
                        "mat-electronics-t2"
                )
        );
    }

    public static Set<String> subsystemIds() {
        return Set.of("sub-t3-weapon", "sub-t3-defense", "sub-t3-exploration", "sub-t3-engineering");
    }

    public static List<String> recoverableSalvageFor(String subsystemId) {
        return List.of(subsystemId + "-scrap");
    }
}
