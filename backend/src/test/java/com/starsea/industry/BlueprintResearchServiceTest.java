package com.starsea.industry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BlueprintResearchServiceTest {

    private InMemoryInventoryLedger inventory;
    private BlueprintCatalog catalog;
    private BlueprintResearchService service;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        catalog = IndustrySeed.catalog();
        service = new BlueprintResearchService(inventory, catalog);
    }

    @Test
    void rejectsResearchWithoutBlueprint() {
        IndustryRejectedException ex = assertThrows(
                IndustryRejectedException.class,
                () -> service.researchMe("pilot-1", "missing-bp", 1, UUID.randomUUID().toString())
        );
        assertEquals("NO_BLUEPRINT", ex.code());
    }

    @Test
    void rejectsResearchPastMeFloor() {
        BlueprintInstance original = service.registerOriginal("pilot-1", "bp-mod-beam-t1");
        // ME 已达上限 10 时不可再研究
        service.forceMe(original.instanceId(), 10);

        IndustryRejectedException ex = assertThrows(
                IndustryRejectedException.class,
                () -> service.researchMe("pilot-1", original.instanceId(), 1, UUID.randomUUID().toString())
        );
        assertEquals("ME_FLOOR", ex.code());
    }

    @Test
    void rejectsResearchPastTeFloor() {
        BlueprintInstance original = service.registerOriginal("pilot-1", "bp-mod-beam-t1");
        service.forceTe(original.instanceId(), 20);

        IndustryRejectedException ex = assertThrows(
                IndustryRejectedException.class,
                () -> service.researchTe("pilot-1", original.instanceId(), 1, UUID.randomUUID().toString())
        );
        assertEquals("TE_FLOOR", ex.code());
    }

    @Test
    void copyInheritsMeTeAndIsLimitedRuns() {
        BlueprintInstance original = service.registerOriginal("pilot-1", "bp-mod-beam-t1");
        service.researchMe("pilot-1", original.instanceId(), 2, UUID.randomUUID().toString());
        service.researchTe("pilot-1", original.instanceId(), 4, UUID.randomUUID().toString());

        BlueprintInstance copy = service.copy("pilot-1", original.instanceId(), 10, UUID.randomUUID().toString());

        assertEquals(2, copy.materialEfficiency());
        assertEquals(4, copy.timeEfficiency());
        assertEquals(10, copy.runsRemaining());
        assertTrue(copy.copy());
    }

    @Test
    void sameCommandIdDoesNotDoubleResearch() {
        BlueprintInstance original = service.registerOriginal("pilot-1", "bp-mod-beam-t1");
        String commandId = UUID.randomUUID().toString();

        BlueprintInstance first = service.researchMe("pilot-1", original.instanceId(), 1, commandId);
        BlueprintInstance second = service.researchMe("pilot-1", original.instanceId(), 1, commandId);

        assertEquals(1, first.materialEfficiency());
        assertEquals(1, second.materialEfficiency());
        assertEquals(1, service.meResearchCount(original.instanceId()));
    }
}
