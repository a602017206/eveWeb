package com.starsea.exploration.wormhole;

public record WormholeTransitResult(
        String transitId,
        String entranceId,
        String pilotId,
        String fromSystemId,
        String toSystemId,
        long consumedMass,
        long remainingMass,
        String commandId
) {
}
