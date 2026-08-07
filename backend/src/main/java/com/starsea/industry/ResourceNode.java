package com.starsea.industry;

public record ResourceNode(
        String nodeId,
        String oreItemId,
        long richness,
        long remaining,
        boolean gas
) {
    public ResourceNode deplete(long amount) {
        return new ResourceNode(nodeId, oreItemId, richness, Math.max(0, remaining - amount), gas);
    }

    public ResourceNode respawn() {
        return new ResourceNode(nodeId, oreItemId, richness, richness, gas);
    }
}
