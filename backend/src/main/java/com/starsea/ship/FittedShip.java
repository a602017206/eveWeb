package com.starsea.ship;

import java.util.List;

public record FittedShip(
        String ownerId,
        String shipInstanceId,
        String hullId,
        List<FittedModule> modules,
        int usedPowerGrid,
        int usedCpu
) {
}
