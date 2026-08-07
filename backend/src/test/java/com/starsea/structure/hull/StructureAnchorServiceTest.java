package com.starsea.structure.hull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StructureAnchorServiceTest {

    private StructureAnchorService service;

    @BeforeEach
    void setUp() {
        service = new StructureAnchorService(StructureSeed.catalog());
    }

    @Test
    void anchorsMicroHullThroughStateMachine() {
        StructureHull hull = service.packageHull("owner-1", StructureClass.MICRO, UUID.randomUUID().toString());
        assertEquals(StructureStatus.PACKAGED, hull.status());

        StructureHull anchoring = service.beginAnchor(hull.structureId(), "sys-border-01", 0.2, UUID.randomUUID().toString());
        assertEquals(StructureStatus.ANCHORING, anchoring.status());

        StructureHull online = service.finishAnchor(hull.structureId(), UUID.randomUUID().toString());
        assertEquals(StructureStatus.ONLINE, online.status());
        assertEquals("sys-border-01", online.systemId());
        assertTrue(online.enabledServices().contains(StructureServiceType.DOCKING));
        assertTrue(online.enabledServices().contains(StructureServiceType.WAREHOUSE));
    }

    @Test
    void rejectsSovereigntyCoreInWormhole() {
        StructureHull hull = service.packageHull("owner-1", StructureClass.SOVEREIGNTY_CORE, UUID.randomUUID().toString());

        StructureRejectedException ex = assertThrows(
                StructureRejectedException.class,
                () -> service.beginAnchor(hull.structureId(), "sys-rift-01", -0.5, UUID.randomUUID().toString())
        );
        assertEquals("REGION_DENIED", ex.code());
        assertEquals(StructureStatus.PACKAGED, service.require(hull.structureId()).status());
    }

    @Test
    void p0StandardEnablesIndustryServiceSetOnly() {
        StructureHull hull = service.packageHull("owner-1", StructureClass.STANDARD, UUID.randomUUID().toString());
        service.beginAnchor(hull.structureId(), "sys-border-01", 0.1, UUID.randomUUID().toString());
        StructureHull online = service.finishAnchor(hull.structureId(), UUID.randomUUID().toString());

        Set<StructureServiceType> expected = Set.of(
                StructureServiceType.DOCKING,
                StructureServiceType.WAREHOUSE,
                StructureServiceType.REFINERY,
                StructureServiceType.COMPONENT,
                StructureServiceType.ASSEMBLY,
                StructureServiceType.SHIPYARD,
                StructureServiceType.MINING_DISPATCH
        );
        assertEquals(expected, online.enabledServices());
        assertTrue(!online.enabledServices().contains(StructureServiceType.MARKET));
    }

    @Test
    void defenseHullEnablesBasicSentry() {
        StructureHull hull = service.packageHull("owner-1", StructureClass.DEFENSE, UUID.randomUUID().toString());
        service.beginAnchor(hull.structureId(), "sys-null-01", -0.2, UUID.randomUUID().toString());
        StructureHull online = service.finishAnchor(hull.structureId(), UUID.randomUUID().toString());

        assertTrue(online.enabledServices().contains(StructureServiceType.BASIC_SENTRY));
        assertTrue(online.enabledServices().contains(StructureServiceType.DOCKING));
    }

    @Test
    void sameCommandIdDoesNotDoublePackage() {
        String commandId = UUID.randomUUID().toString();
        StructureHull first = service.packageHull("owner-1", StructureClass.MICRO, commandId);
        StructureHull second = service.packageHull("owner-1", StructureClass.MICRO, commandId);

        assertEquals(first.structureId(), second.structureId());
        assertEquals(1, service.hullCountForCommand(commandId));
    }
}
