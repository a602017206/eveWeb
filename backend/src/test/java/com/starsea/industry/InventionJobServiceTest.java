package com.starsea.industry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InventionJobServiceTest {

    private InMemoryInventoryLedger inventory;
    private InventionJobService invention;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        invention = new InventionJobService(inventory, InventionCatalog.p0());
    }

    @Test
    void failureStillConsumesInputs() {
        seedInputs("pilot-1");
        InventionResult result = invention.invent(
                "pilot-1",
                "inv-beam-t2",
                0L,
                UUID.randomUUID().toString()
        );

        assertEquals(InventionOutcome.FAILED, result.outcome());
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "bp-mod-beam-t1-copy"));
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "datacore-electronics"));
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "relic-fragment"));
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "bp-mod-beam-t2"));
    }

    @Test
    void successConsumesInputsAndGrantsT2BlueprintRuns() {
        seedInputs("pilot-1");
        InventionResult result = invention.invent(
                "pilot-1",
                "inv-beam-t2",
                99L,
                UUID.randomUUID().toString()
        );

        assertEquals(InventionOutcome.SUCCESS, result.outcome());
        assertTrue(result.outputRuns() > 0);
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "bp-mod-beam-t1-copy"));
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", "bp-mod-beam-t2"));
    }

    @Test
    void sameCommandIdDoesNotDoubleConsume() {
        seedInputs("pilot-1");
        inventory.deposit("pilot-1", "HANGAR", "bp-mod-beam-t1-copy", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "datacore-electronics", 2, null);
        inventory.deposit("pilot-1", "HANGAR", "relic-fragment", 1, null);
        String commandId = UUID.randomUUID().toString();

        invention.invent("pilot-1", "inv-beam-t2", 0L, commandId);
        invention.invent("pilot-1", "inv-beam-t2", 0L, commandId);

        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", "bp-mod-beam-t1-copy"));
        assertEquals(1, invention.jobCountForCommand(commandId));
    }

    private void seedInputs(String ownerId) {
        inventory.deposit(ownerId, "HANGAR", "bp-mod-beam-t1-copy", 1, null);
        inventory.deposit(ownerId, "HANGAR", "datacore-electronics", 2, null);
        inventory.deposit(ownerId, "HANGAR", "relic-fragment", 1, null);
    }
}
