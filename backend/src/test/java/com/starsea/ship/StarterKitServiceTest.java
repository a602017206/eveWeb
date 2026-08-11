package com.starsea.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StarterKitServiceTest {
    private InMemoryInventoryLedger ledger;
    private StarterKitService starter;
    private ShipAssetCatalog catalog;

    @BeforeEach
    void setUp() {
        ledger = new InMemoryInventoryLedger();
        starter = new StarterKitService(ledger);
        catalog = ShipSeed.catalog();
    }

    @Test
    void claimsOnceOnly() {
        starter.claim("pilot-1", "HANGAR@station-core-01", "hull-frigate-yaohuan-01");
        assertTrue(starter.hasClaimed("pilot-1"));
        assertEquals(1, ledger.quantity("pilot-1", "HANGAR@station-core-01", "hull-frigate-yaohuan-01"));
        InventoryRejectedException rejected = assertThrows(
                InventoryRejectedException.class,
                () -> starter.claim("pilot-1", "HANGAR@station-core-01", "hull-frigate-yaohuan-01")
        );
        assertEquals("ALREADY_CLAIMED", rejected.code());
    }

    @Test
    void rejectsHoldOverVolume() {
        String hold = "HOLD@local-ship-1";
        assertThrows(InventoryRejectedException.class, () -> StarterKitService.assertHoldCapacity(
                ledger,
                catalog,
                "pilot-2",
                hold,
                "hull-frigate-yaohuan-01",
                "hull-frigate-yaohuan-01",
                20
        ));
    }
}
