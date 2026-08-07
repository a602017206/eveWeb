package com.starsea.industry;

public record BlueprintInstance(
        String instanceId,
        String ownerId,
        String blueprintTypeId,
        int materialEfficiency,
        int timeEfficiency,
        Integer runsRemaining,
        boolean copy
) {
}
