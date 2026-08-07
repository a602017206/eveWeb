package com.starsea.structure.hull;

import java.util.Set;

public record StructureDefinition(
        StructureClass structureClass,
        int serviceSlots,
        long storageVolume,
        Set<StructureServiceType> p0Services,
        boolean allowsWormhole,
        boolean allowsLowSec,
        boolean allowsNullSec,
        boolean allowsHighSec
) {
}
