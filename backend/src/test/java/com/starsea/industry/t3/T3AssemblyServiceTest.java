package com.starsea.industry.t3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.release.ContentReleaseGate;
import com.starsea.release.ContentTier;
import com.starsea.release.ReleaseGateCatalog;
import com.starsea.release.ReleaseGateRejectedException;
import com.starsea.release.ReleaseMetrics;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class T3AssemblyServiceTest {

    private InMemoryInventoryLedger inventory;
    private ContentReleaseGate gate;
    private T3AssemblyService t3;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        gate = new ContentReleaseGate(ReleaseGateCatalog.defaults());
        t3 = new T3AssemblyService(inventory, gate, T3Catalog.p0());
    }

    @Test
    void parseAndAssembleRequireP2Gate() {
        inventory.deposit("pilot-1", "HANGAR", "ancient-core-t3", 1, null);
        ReleaseGateRejectedException ex = assertThrows(
                ReleaseGateRejectedException.class,
                () -> t3.parseAncientCore("pilot-1", "ancient-core-t3", UUID.randomUUID().toString())
        );
        assertEquals("TIER_LOCKED", ex.code());
    }

    @Test
    void parseCoreThenAssembleModularCruiser() {
        unlockP2();
        inventory.deposit("pilot-1", "HANGAR", "ancient-core-t3", 1, null);
        T3ParseResult parsed = t3.parseAncientCore("pilot-1", "ancient-core-t3", UUID.randomUUID().toString());
        assertEquals("bp-hull-t3-cruiser-core", parsed.coreBlueprintItemId());
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "ancient-core-t3"));
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", "bp-hull-t3-cruiser-core"));

        inventory.deposit("pilot-1", "HANGAR", "sub-t3-weapon", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "sub-t3-defense", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "mat-electronics-t2", 30, null);

        T3ShipInstance ship = t3.assemble(
                "pilot-1",
                "bp-hull-t3-cruiser-core",
                List.of("sub-t3-weapon", "sub-t3-defense"),
                UUID.randomUUID().toString()
        );
        assertEquals("hull-t3-cruiser-yaohuan-01", ship.hullId());
        assertEquals(2, ship.subsystemIds().size());
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", ship.instanceId()));
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "sub-t3-weapon"));
    }

    @Test
    void swapSubsystemConsumesToolAndRecoversPartialMaterials() {
        unlockP2();
        inventory.deposit("pilot-1", "HANGAR", "ancient-core-t3", 1, null);
        t3.parseAncientCore("pilot-1", "ancient-core-t3", UUID.randomUUID().toString());
        inventory.deposit("pilot-1", "HANGAR", "sub-t3-weapon", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "sub-t3-defense", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "mat-electronics-t2", 30, null);
        T3ShipInstance ship = t3.assemble(
                "pilot-1",
                "bp-hull-t3-cruiser-core",
                List.of("sub-t3-weapon", "sub-t3-defense"),
                UUID.randomUUID().toString()
        );

        inventory.deposit("pilot-1", "HANGAR", "sub-t3-exploration", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "tool-t3-refit", 1, null);
        T3SwapResult swap = t3.swapSubsystem(
                "pilot-1",
                ship.instanceId(),
                "sub-t3-weapon",
                "sub-t3-exploration",
                UUID.randomUUID().toString()
        );
        assertTrue(swap.recoveredQuantity() > 0);
        assertTrue(swap.recoveredQuantity() < swap.fullSubsystemValue());
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "tool-t3-refit"));
        assertTrue(t3.require(ship.instanceId()).subsystemIds().contains("sub-t3-exploration"));
        assertTrue(!t3.require(ship.instanceId()).subsystemIds().contains("sub-t3-weapon"));
    }

    @Test
    void assembleRejectsFewerThanTwoSubsystems() {
        unlockP2();
        inventory.deposit("pilot-1", "HANGAR", "bp-hull-t3-cruiser-core", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "sub-t3-weapon", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "mat-electronics-t2", 30, null);
        T3RejectedException ex = assertThrows(
                T3RejectedException.class,
                () -> t3.assemble("pilot-1", "bp-hull-t3-cruiser-core", List.of("sub-t3-weapon"), UUID.randomUUID().toString())
        );
        assertEquals("SUBSYSTEM_COUNT", ex.code());
    }

    private void unlockP2() {
        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        assertTrue(gate.isUnlocked(ContentTier.P2_HEAVY));
    }
}
