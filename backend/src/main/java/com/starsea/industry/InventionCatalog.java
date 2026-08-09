package com.starsea.industry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class InventionCatalog {
    private InventionCatalog() {
    }

    public static Map<String, InventionRecipe> p0() {
        Map<String, InventionRecipe> map = new LinkedHashMap<>();
        map.put("inv-beam-t2", new InventionRecipe(
                "inv-beam-t2",
                "bp-mod-beam-t2",
                1,
                0.4,
                List.of(
                        new InventionInput("bp-mod-beam-t1-copy", 1),
                        new InventionInput("datacore-electronics", 2),
                        new InventionInput("relic-fragment", 1)
                )
        ));
        return Map.copyOf(map);
    }
}
