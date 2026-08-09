package com.starsea.industry;

public record InventionResult(
        String jobId,
        String recipeId,
        InventionOutcome outcome,
        int outputRuns,
        String commandId
) {
}
