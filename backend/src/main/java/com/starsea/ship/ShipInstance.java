package com.starsea.ship;

import com.starsea.navigation.ShipClass;
import com.starsea.release.ContentTier;

public record ShipInstance(
        String instanceId,
        String ownerId,
        String hullId,
        ShipClass shipClass,
        long mass,
        ContentTier contentTier,
        String commandId
) {
}
