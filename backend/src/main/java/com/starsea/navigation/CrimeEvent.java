package com.starsea.navigation;

public record CrimeEvent(
        String systemId,
        String action,
        String actorPilotId,
        String responseForce,
        int responseSeconds
) {
}
