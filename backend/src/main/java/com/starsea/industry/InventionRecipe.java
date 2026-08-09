package com.starsea.industry;

import java.util.List;
import java.util.Map;

public record InventionRecipe(
        String recipeId,
        String outputBlueprintItemId,
        int outputRuns,
        double successChance,
        List<InventionInput> inputs
) {
}
