package com.starsea.exploration.wormhole;

import java.time.Instant;

public record WormholeEntranceView(
        String entranceId,
        String fromSystemId,
        String toSystemId,
        long remainingMass,
        long singleTransitMassCap,
        Instant expiresAt,
        boolean discovered
) {
}
