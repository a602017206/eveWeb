package com.starsea.structure.service;

import com.starsea.structure.hull.StructureServiceType;

public record InstalledService(
        String instanceId,
        String structureId,
        StructureServiceType serviceType,
        ServiceRuntimeStatus status,
        int fuelPriority,
        int powerDraw,
        int bandwidthDraw
) {
    InstalledService withStatus(ServiceRuntimeStatus next) {
        return new InstalledService(
                instanceId, structureId, serviceType, next, fuelPriority, powerDraw, bandwidthDraw
        );
    }
}
