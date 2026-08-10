package com.starsea.localspace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import com.starsea.navigation.InMemoryPilotLocationStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LocalSpaceServiceTest {
    private LocalSpaceService service;
    private InMemoryInventoryLedger ledger;

    @BeforeEach
    void setUp() {
        InMemoryCelestialCatalog catalog = new InMemoryCelestialCatalog();
        catalog.putAll(CelestialSeed.seedHomeAndNeighbors());
        service = new LocalSpaceService(catalog, new InMemoryPilotLocationStore());
        ledger = new InMemoryInventoryLedger();
    }

    @Test
    void listsCelestialsForHomeSystem() {
        assertTrue(service.listCelestials(CelestialSeed.HOME_SYSTEM).size() >= 5);
    }

    @Test
    void warpThenDockAtHarborStation() {
        PilotLocalState spawned = service.ensureState("pilot-a", CelestialSeed.HOME_SYSTEM);
        assertEquals(PilotLocalStatus.IN_SPACE, spawned.status());

        PilotLocalState warped = service.warp("pilot-a", CelestialSeed.HOME_STATION_CELESTIAL);
        assertEquals(CelestialSeed.HOME_STATION_CELESTIAL, warped.nearCelestialId());

        PilotLocalState docked = service.dock("pilot-a", CelestialSeed.HOME_STATION_CELESTIAL);
        assertEquals(PilotLocalStatus.DOCKED, docked.status());
        assertEquals(CelestialSeed.HOME_STATION_STRUCTURE, docked.dockedStructureId());
    }

    @Test
    void refusesDockWhenTooFar() {
        service.ensureState("pilot-b", CelestialSeed.HOME_SYSTEM);
        service.warp("pilot-b", "cel-belt-sys-core-01-01");
        LocalSpaceRejectedException rejected = assertThrows(
                LocalSpaceRejectedException.class,
                () -> service.dock("pilot-b", CelestialSeed.HOME_STATION_CELESTIAL)
        );
        assertEquals("TOO_FAR", rejected.code());
    }

    @Test
    void arriveResetsPoseAfterSystemChange() {
        service.ensureState("pilot-c", CelestialSeed.HOME_SYSTEM);
        service.warp("pilot-c", "cel-belt-sys-core-01-01");
        PilotLocalState arrived = service.arriveInSystem("pilot-c", "sys-border-01", "local-ship-1");
        assertEquals("sys-border-01", arrived.systemId());
        assertEquals(PilotLocalStatus.IN_SPACE, arrived.status());
    }

    @Test
    void transfersBetweenHangarAndHold() {
        String hangar = LocalSpaceService.hangarContainer(CelestialSeed.HOME_STATION_STRUCTURE);
        String hold = LocalSpaceService.holdContainer("local-ship-1");
        ledger.deposit("pilot-d", hangar, "mod-beam-t1", 2, "bp");
        ledger.transfer("pilot-d", hangar, hold, "mod-beam-t1", 1);
        assertEquals(1, ledger.quantity("pilot-d", hangar, "mod-beam-t1"));
        assertEquals(1, ledger.quantity("pilot-d", hold, "mod-beam-t1"));
        assertThrows(InventoryRejectedException.class, () -> ledger.transfer("pilot-d", hangar, hold, "mod-beam-t1", 5));
    }
}
