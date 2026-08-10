package com.starsea.industry.t3;

import java.util.List;

public record T3Recipe(
        String coreBlueprintItemId,
        String outputHullId,
        int minSubsystems,
        int maxSubsystems,
        long materialQuantity,
        String materialItemId
) {
}
