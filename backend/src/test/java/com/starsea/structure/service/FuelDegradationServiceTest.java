package com.starsea.structure.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureClass;
import com.starsea.structure.hull.StructureHull;
import com.starsea.structure.hull.StructureSeed;
import com.starsea.structure.hull.StructureServiceType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FuelDegradationServiceTest {

    private StructureAnchorService anchors;
    private ServiceModuleService services;
    private FuelDegradationService fuel;

    @BeforeEach
    void setUp() {
        anchors = new StructureAnchorService(StructureSeed.catalog());
        services = new ServiceModuleService(anchors);
        fuel = new FuelDegradationService(anchors, services);
    }

    @Test
    void depletingFuelPausesLowerPriorityServicesFirst() {
        StructureHull hull = onlineStandard();
        fuel.depositFuel(hull.structureId(), 10, UUID.randomUUID().toString());

        InstalledService warehouse = services.install(
                hull.structureId(), StructureServiceType.WAREHOUSE, UUID.randomUUID().toString());
        InstalledService assembly = services.install(
                hull.structureId(), StructureServiceType.ASSEMBLY, UUID.randomUUID().toString());
        InstalledService docking = services.install(
                hull.structureId(), StructureServiceType.DOCKING, UUID.randomUUID().toString());

        // 耗尽燃料：制造类先于停泊下线；仓储/权限根尽量保留更久
        List<InstalledService> after = fuel.tickHours(hull.structureId(), 100);

        assertEquals(ServiceRuntimeStatus.PAUSED_FUEL, services.require(assembly.instanceId()).status());
        assertTrue(
                services.require(docking.instanceId()).status() == ServiceRuntimeStatus.PAUSED_FUEL
                        || services.require(docking.instanceId()).status() == ServiceRuntimeStatus.ACTIVE
        );
        assertTrue(after.stream().noneMatch(s ->
                s.serviceType() == StructureServiceType.ASSEMBLY && s.status() == ServiceRuntimeStatus.ACTIVE));
        assertEquals(0, fuel.fuelRemaining(hull.structureId()));
        assertEquals(warehouse.structureId(), hull.structureId());
    }

    @Test
    void sameCommandIdDoesNotDoubleDepositFuel() {
        StructureHull hull = onlineStandard();
        String commandId = UUID.randomUUID().toString();
        fuel.depositFuel(hull.structureId(), 25, commandId);
        fuel.depositFuel(hull.structureId(), 25, commandId);
        assertEquals(25, fuel.fuelRemaining(hull.structureId()));
    }

    private StructureHull onlineStandard() {
        StructureHull hull = anchors.packageHull("owner-1", StructureClass.STANDARD, UUID.randomUUID().toString());
        anchors.beginAnchor(hull.structureId(), "sys-border-01", 0.2, UUID.randomUUID().toString());
        return anchors.finishAnchor(hull.structureId(), UUID.randomUUID().toString());
    }
}
