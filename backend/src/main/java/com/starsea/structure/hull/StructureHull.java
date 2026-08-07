package com.starsea.structure.hull;

import java.util.Set;

public record StructureHull(
        String structureId,
        String ownerId,
        StructureClass structureClass,
        StructureStatus status,
        String systemId,
        double systemSecurity,
        Set<StructureServiceType> enabledServices
) {
    StructureHull withStatus(StructureStatus next) {
        return new StructureHull(structureId, ownerId, structureClass, next, systemId, systemSecurity, enabledServices);
    }

    StructureHull anchoring(String systemId, double security) {
        return new StructureHull(
                structureId,
                ownerId,
                structureClass,
                StructureStatus.ANCHORING,
                systemId,
                security,
                enabledServices
        );
    }

    StructureHull online(Set<StructureServiceType> services) {
        return new StructureHull(
                structureId,
                ownerId,
                structureClass,
                StructureStatus.ONLINE,
                systemId,
                systemSecurity,
                Set.copyOf(services)
        );
    }
}
