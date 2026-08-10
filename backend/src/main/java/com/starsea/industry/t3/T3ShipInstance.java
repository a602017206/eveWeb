package com.starsea.industry.t3;

import java.util.List;

public record T3ShipInstance(
        String instanceId,
        String ownerId,
        String hullId,
        List<String> subsystemIds,
        String commandId
) {
}
