package com.starsea.structure.hull;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

public final class StructureSeed {
    private StructureSeed() {
    }

    public static Map<StructureClass, StructureDefinition> catalog() {
        Map<StructureClass, StructureDefinition> map = new EnumMap<>(StructureClass.class);
        map.put(StructureClass.MICRO, new StructureDefinition(
                StructureClass.MICRO,
                2,
                5_000,
                Set.of(StructureServiceType.DOCKING, StructureServiceType.WAREHOUSE),
                true,
                true,
                true,
                false
        ));
        map.put(StructureClass.STANDARD, new StructureDefinition(
                StructureClass.STANDARD,
                5,
                50_000,
                Set.of(
                        StructureServiceType.DOCKING,
                        StructureServiceType.WAREHOUSE,
                        StructureServiceType.REFINERY,
                        StructureServiceType.COMPONENT,
                        StructureServiceType.ASSEMBLY,
                        StructureServiceType.SHIPYARD,
                        StructureServiceType.MINING_DISPATCH
                ),
                true,
                true,
                true,
                false
        ));
        map.put(StructureClass.DEFENSE, new StructureDefinition(
                StructureClass.DEFENSE,
                3,
                8_000,
                Set.of(
                        StructureServiceType.DOCKING,
                        StructureServiceType.WAREHOUSE,
                        StructureServiceType.BASIC_SENTRY
                ),
                true,
                true,
                true,
                false
        ));
        map.put(StructureClass.SOVEREIGNTY_CORE, new StructureDefinition(
                StructureClass.SOVEREIGNTY_CORE,
                4,
                20_000,
                Set.of(StructureServiceType.DOCKING, StructureServiceType.WAREHOUSE),
                false,
                false,
                true,
                false
        ));
        return Map.copyOf(map);
    }
}
