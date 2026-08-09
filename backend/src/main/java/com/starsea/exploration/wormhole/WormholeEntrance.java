package com.starsea.exploration.wormhole;

import java.time.Instant;

public record WormholeEntrance(
        String entranceId,
        String fromSystemId,
        String toSystemId,
        long massBudget,
        long remainingMass,
        long singleTransitMassCap,
        Instant expiresAt,
        boolean collapsed
) {
}
