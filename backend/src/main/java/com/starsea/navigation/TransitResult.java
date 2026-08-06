package com.starsea.navigation;

public record TransitResult(
        String pilotId,
        String linkId,
        String fromSystemId,
        String toSystemId,
        long consumedMass,
        long remainingMass,
        MassBand massBand,
        int remainingFuel
) {
}
