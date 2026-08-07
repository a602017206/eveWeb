package com.starsea.industry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MiningCycleServiceTest {

    private InMemoryInventoryLedger inventory;
    private MiningCycleService service;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        service = new MiningCycleService(inventory, IndustrySeed.belts());
    }

    @Test
    void miningCycleDepositsOreIntoHold() {
        MiningCycleResult result = service.cycle(
                "pilot-1",
                "belt-core-01",
                "HOLD",
                1,
                UUID.randomUUID().toString()
        );

        assertTrue(result.quantity() > 0);
        assertEquals("ore-iron-crystal", result.oreItemId());
        assertEquals(result.quantity(), inventory.quantity("pilot-1", "HOLD", "ore-iron-crystal"));
    }

    @Test
    void depletedBeltRejectsFurtherCyclesUntilRespawn() {
        String beltId = "belt-sparse-01";
        // 低丰度带：一次采空
        service.cycle("pilot-1", beltId, "HOLD", 1, UUID.randomUUID().toString());

        IndustryRejectedException ex = assertThrows(
                IndustryRejectedException.class,
                () -> service.cycle("pilot-1", beltId, "HOLD", 1, UUID.randomUUID().toString())
        );
        assertEquals("BELT_DEPLETED", ex.code());

        service.respawn(beltId);
        MiningCycleResult after = service.cycle("pilot-2", beltId, "HOLD", 1, UUID.randomUUID().toString());
        assertTrue(after.quantity() > 0);
    }

    @Test
    void sameCommandIdDoesNotDoubleMine() {
        String commandId = UUID.randomUUID().toString();
        MiningCycleResult first = service.cycle("pilot-1", "belt-core-01", "HOLD", 1, commandId);
        MiningCycleResult second = service.cycle("pilot-1", "belt-core-01", "HOLD", 1, commandId);

        assertEquals(first.quantity(), second.quantity());
        assertEquals(first.quantity(), inventory.quantity("pilot-1", "HOLD", "ore-iron-crystal"));
        assertEquals(1, service.cycleCountForCommand(commandId));
    }

    @Test
    void gasCloudCycleProducesIndustrialGas() {
        MiningCycleResult result = service.cycle(
                "pilot-1",
                "gas-core-01",
                "HOLD",
                1,
                UUID.randomUUID().toString()
        );

        assertEquals("gas-ion", result.oreItemId());
        assertTrue(inventory.quantity("pilot-1", "HOLD", "gas-ion") > 0);
    }
}
