package com.starsea.industry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ManufacturingJobServiceTest {

    private InMemoryInventoryLedger inventory;
    private BlueprintCatalog catalog;
    private BlueprintResearchService blueprints;
    private InMemoryIndustryOutbox outbox;
    private ManufacturingJobService service;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        catalog = IndustrySeed.catalog();
        blueprints = new BlueprintResearchService(inventory, catalog);
        outbox = new InMemoryIndustryOutbox();
        service = new ManufacturingJobService(inventory, catalog, blueprints, outbox);
    }

    @Test
    void rejectsStartWithoutFacility() {
        BlueprintInstance bp = blueprints.registerOriginal("pilot-1", "bp-mod-beam-t1");
        seedMaterials("pilot-1");

        IndustryRejectedException ex = assertThrows(
                IndustryRejectedException.class,
                () -> service.start(
                        "pilot-1",
                        bp.instanceId(),
                        "station-none",
                        1,
                        UUID.randomUUID().toString()
                )
        );
        assertEquals("NO_FACILITY", ex.code());
    }

    @Test
    void rejectsStartWithoutMaterials() {
        BlueprintInstance bp = blueprints.registerOriginal("pilot-1", "bp-mod-beam-t1");
        service.registerFacility("station-core-01", FacilityType.ASSEMBLY);

        IndustryRejectedException ex = assertThrows(
                IndustryRejectedException.class,
                () -> service.start(
                        "pilot-1",
                        bp.instanceId(),
                        "station-core-01",
                        1,
                        UUID.randomUUID().toString()
                )
        );
        assertEquals("NO_MATERIALS", ex.code());
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "mat-electronics-t1"));
    }

    @Test
    void pauseDoesNotUnlockLockedInputs() {
        BlueprintInstance bp = blueprints.registerOriginal("pilot-1", "bp-mod-beam-t1");
        service.registerFacility("station-core-01", FacilityType.ASSEMBLY);
        seedMaterials("pilot-1");

        ManufacturingJob job = service.start(
                "pilot-1",
                bp.instanceId(),
                "station-core-01",
                1,
                UUID.randomUUID().toString()
        );
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "mat-electronics-t1"));

        ManufacturingJob paused = service.pause(job.jobId());
        assertEquals(JobStatus.PAUSED, paused.status());
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "mat-electronics-t1"));
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "mat-alloy-t1"));
    }

    @Test
    void claimWritesOutboxAndDeliversOutputOnce() {
        BlueprintInstance bp = blueprints.registerOriginal("pilot-1", "bp-mod-beam-t1");
        service.registerFacility("station-core-01", FacilityType.ASSEMBLY);
        seedMaterials("pilot-1");
        String commandId = UUID.randomUUID().toString();

        ManufacturingJob job = service.start("pilot-1", bp.instanceId(), "station-core-01", 1, commandId);
        ManufacturingJob ready = service.complete(job.jobId());
        assertEquals(JobStatus.READY, ready.status());

        ManufacturingJob claimed = service.claim(job.jobId(), commandId + "-claim");
        assertEquals(JobStatus.CLAIMED, claimed.status());
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", "mod-beam-t1"));
        assertTrue(outbox.events().stream().anyMatch(e -> e.eventType().equals("industry.job.claimed")));

        ManufacturingJob replay = service.claim(job.jobId(), commandId + "-claim");
        assertEquals(JobStatus.CLAIMED, replay.status());
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", "mod-beam-t1"));
        assertEquals(1, outbox.countByType("industry.job.claimed"));
    }

    @Test
    void sameStartCommandIdDoesNotDoubleDeductMaterials() {
        BlueprintInstance bp = blueprints.registerOriginal("pilot-1", "bp-mod-beam-t1");
        service.registerFacility("station-core-01", FacilityType.ASSEMBLY);
        // 两倍材料，若双扣会清零；单扣应剩一半
        inventory.deposit("pilot-1", "HANGAR", "mat-electronics-t1", 40, null);
        inventory.deposit("pilot-1", "HANGAR", "mat-alloy-t1", 20, null);
        String commandId = UUID.randomUUID().toString();

        service.start("pilot-1", bp.instanceId(), "station-core-01", 1, commandId);
        service.start("pilot-1", bp.instanceId(), "station-core-01", 1, commandId);

        assertEquals(20, inventory.quantity("pilot-1", "HANGAR", "mat-electronics-t1"));
        assertEquals(10, inventory.quantity("pilot-1", "HANGAR", "mat-alloy-t1"));
        assertEquals(1, service.jobCountForCommand(commandId));
    }

    @Test
    void refineConvertsOreWithFuel() {
        service.registerFacility("station-core-01", FacilityType.REFINERY);
        inventory.deposit("pilot-1", "HANGAR", "ore-iron-crystal", 100, null);
        inventory.deposit("pilot-1", "HANGAR", "fuel-industrial", 5, null);

        List<BillOfMaterial> outputs = service.refine(
                "pilot-1",
                "station-core-01",
                "ore-iron-crystal",
                100,
                UUID.randomUUID().toString()
        );

        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "ore-iron-crystal"));
        assertTrue(inventory.quantity("pilot-1", "HANGAR", "mat-alloy-t1") > 0);
        assertTrue(outputs.stream().anyMatch(b -> b.itemId().equals("mat-alloy-t1")));
    }

    private void seedMaterials(String ownerId) {
        inventory.deposit(ownerId, "HANGAR", "mat-electronics-t1", 20, null);
        inventory.deposit(ownerId, "HANGAR", "mat-alloy-t1", 10, null);
    }
}
