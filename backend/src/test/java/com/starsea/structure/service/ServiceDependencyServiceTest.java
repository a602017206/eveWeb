package com.starsea.structure.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureClass;
import com.starsea.structure.hull.StructureHull;
import com.starsea.structure.hull.StructureSeed;
import com.starsea.structure.hull.StructureServiceType;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServiceDependencyServiceTest {

    private StructureAnchorService anchors;
    private ServiceModuleService services;

    @BeforeEach
    void setUp() {
        anchors = new StructureAnchorService(StructureSeed.catalog());
        services = new ServiceModuleService(anchors);
    }

    @Test
    void destroyingServiceDoesNotDestroyHull() {
        StructureHull hull = onlineStandard();
        InstalledService shipyard = services.install(
                hull.structureId(),
                StructureServiceType.SHIPYARD,
                UUID.randomUUID().toString()
        );
        services.destroyService(shipyard.instanceId(), UUID.randomUUID().toString());

        assertEquals(ServiceRuntimeStatus.DESTROYED, services.require(shipyard.instanceId()).status());
        assertEquals(com.starsea.structure.hull.StructureStatus.ONLINE, anchors.require(hull.structureId()).status());
        assertTrue(services.listForStructure(hull.structureId()).stream()
                .anyMatch(s -> s.serviceType() == StructureServiceType.SHIPYARD
                        && s.status() == ServiceRuntimeStatus.DESTROYED));
    }

    @Test
    void shipyardPausesWithoutComponentDependency() {
        StructureHull hull = onlineStandard();
        InstalledService shipyard = services.install(
                hull.structureId(),
                StructureServiceType.SHIPYARD,
                UUID.randomUUID().toString()
        );

        assertEquals(ServiceRuntimeStatus.PAUSED_DEPENDENCY, shipyard.status());
        assertFalse(services.isProviding(shipyard.instanceId()));
    }

    @Test
    void shipyardActivatesWhenComponentAndWarehouseOnline() {
        StructureHull hull = onlineStandard();
        services.install(hull.structureId(), StructureServiceType.WAREHOUSE, UUID.randomUUID().toString());
        services.install(hull.structureId(), StructureServiceType.COMPONENT, UUID.randomUUID().toString());
        InstalledService shipyard = services.install(
                hull.structureId(),
                StructureServiceType.SHIPYARD,
                UUID.randomUUID().toString()
        );

        assertEquals(ServiceRuntimeStatus.ACTIVE, shipyard.status());
        assertTrue(services.isProviding(shipyard.instanceId()));
    }

    private StructureHull onlineStandard() {
        StructureHull hull = anchors.packageHull("owner-1", StructureClass.STANDARD, UUID.randomUUID().toString());
        anchors.beginAnchor(hull.structureId(), "sys-border-01", 0.2, UUID.randomUUID().toString());
        return anchors.finishAnchor(hull.structureId(), UUID.randomUUID().toString());
    }
}
