package com.starsea.industry.planetary;

public record PlanetaryExtractor(
        String extractorId,
        String systemId,
        String planetId,
        String outputItemId,
        long remaining
) {
}
