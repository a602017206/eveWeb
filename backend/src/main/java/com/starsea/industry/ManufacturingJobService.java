package com.starsea.industry;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ManufacturingJobService {
    private final InMemoryInventoryLedger inventory;
    private final BlueprintCatalog catalog;
    private final BlueprintResearchService blueprints;
    private final InMemoryIndustryOutbox outbox;
    private final Map<String, FacilityType> facilities = new ConcurrentHashMap<>();
    private final Map<String, ManufacturingJob> jobs = new ConcurrentHashMap<>();
    private final Map<String, ManufacturingJob> byStartCommand = new ConcurrentHashMap<>();
    private final Map<String, ManufacturingJob> byClaimCommand = new ConcurrentHashMap<>();
    private final Map<String, List<BillOfMaterial>> byRefineCommand = new ConcurrentHashMap<>();

    public ManufacturingJobService(
            InMemoryInventoryLedger inventory,
            BlueprintCatalog catalog,
            BlueprintResearchService blueprints,
            InMemoryIndustryOutbox outbox
    ) {
        this.inventory = inventory;
        this.catalog = catalog;
        this.blueprints = blueprints;
        this.outbox = outbox;
    }

    public void registerFacility(String facilityId, FacilityType type) {
        facilities.put(facilityId, type);
    }

    public ManufacturingJob start(
            String ownerId,
            String blueprintInstanceId,
            String facilityId,
            int runs,
            String commandId
    ) {
        ManufacturingJob cached = byStartCommand.get(commandId);
        if (cached != null) {
            return cached;
        }

        FacilityType facilityType = facilities.get(facilityId);
        if (facilityType == null) {
            throw new IndustryRejectedException("NO_FACILITY", "Facility not available: " + facilityId);
        }

        BlueprintInstance blueprint = blueprints.requireOwned(ownerId, blueprintInstanceId);
        BlueprintDefinition definition = catalog.require(blueprint.blueprintTypeId());
        if (definition.requiredFacility() != facilityType) {
            throw new IndustryRejectedException("NO_FACILITY", "Facility type mismatch");
        }
        if (blueprint.copy() && blueprint.runsRemaining() != null && blueprint.runsRemaining() < runs) {
            throw new IndustryRejectedException("NO_RUNS", "Insufficient blueprint runs");
        }

        List<BillOfMaterial> required = materialsFor(definition, blueprint.materialEfficiency(), runs);
        if (!hasMaterials(ownerId, required)) {
            throw new IndustryRejectedException("NO_MATERIALS", "Missing materials for job");
        }
        lockMaterials(ownerId, required);

        if (blueprint.copy() && blueprint.runsRemaining() != null) {
            blueprints.applyRuns(blueprint.instanceId(), blueprint.runsRemaining() - runs);
        }

        String jobId = "job-" + UUID.randomUUID();
        ManufacturingJob job = new ManufacturingJob(
                jobId,
                ownerId,
                blueprintInstanceId,
                facilityId,
                definition.outputItemId(),
                definition.outputQuantity() * runs,
                JobStatus.RUNNING,
                commandId,
                null
        );
        jobs.put(jobId, job);
        byStartCommand.put(commandId, job);
        outbox.append(new IndustryOutboxEvent(
                UUID.randomUUID().toString(),
                commandId,
                jobId,
                "industry.job.started",
                "{\"output\":\"" + definition.outputItemId() + "\"}"
        ));
        return job;
    }

    public ManufacturingJob pause(String jobId) {
        ManufacturingJob job = requireJob(jobId);
        if (job.status() != JobStatus.RUNNING && job.status() != JobStatus.PAUSED) {
            throw new IndustryRejectedException("BAD_STATUS", "Cannot pause job in " + job.status());
        }
        ManufacturingJob paused = job.withStatus(JobStatus.PAUSED);
        jobs.put(jobId, paused);
        return paused;
    }

    public ManufacturingJob complete(String jobId) {
        ManufacturingJob job = requireJob(jobId);
        if (job.status() != JobStatus.RUNNING && job.status() != JobStatus.PAUSED) {
            throw new IndustryRejectedException("BAD_STATUS", "Cannot complete job in " + job.status());
        }
        ManufacturingJob ready = job.withStatus(JobStatus.READY);
        jobs.put(jobId, ready);
        outbox.append(new IndustryOutboxEvent(
                UUID.randomUUID().toString(),
                job.startCommandId(),
                jobId,
                "industry.job.completed",
                "{\"status\":\"READY\"}"
        ));
        return ready;
    }

    public ManufacturingJob claim(String jobId, String commandId) {
        ManufacturingJob cached = byClaimCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        ManufacturingJob job = requireJob(jobId);
        if (job.status() == JobStatus.CLAIMED) {
            byClaimCommand.put(commandId, job);
            return job;
        }
        if (job.status() != JobStatus.READY) {
            throw new IndustryRejectedException("BAD_STATUS", "Job not ready to claim");
        }
        inventory.deposit(job.ownerId(), "HANGAR", job.outputItemId(), job.outputQuantity(), job.blueprintInstanceId());
        ManufacturingJob claimed = job.claimed(commandId);
        jobs.put(jobId, claimed);
        byClaimCommand.put(commandId, claimed);
        outbox.append(new IndustryOutboxEvent(
                UUID.randomUUID().toString(),
                commandId,
                jobId,
                "industry.job.claimed",
                "{\"item\":\"" + job.outputItemId() + "\",\"qty\":" + job.outputQuantity() + "}"
        ));
        return claimed;
    }

    public List<BillOfMaterial> refine(
            String ownerId,
            String facilityId,
            String oreItemId,
            long oreQuantity,
            String commandId
    ) {
        List<BillOfMaterial> cached = byRefineCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        FacilityType type = facilities.get(facilityId);
        if (type != FacilityType.REFINERY) {
            throw new IndustryRejectedException("NO_FACILITY", "Refinery required");
        }
        long fuelCost = IndustrySeed.refineFuelCost(oreQuantity);
        List<BillOfMaterial> outputs = IndustrySeed.refineOutputs(oreItemId, oreQuantity);
        try {
            inventory.withdraw(ownerId, "HANGAR", oreItemId, oreQuantity);
            inventory.withdraw(ownerId, "HANGAR", "fuel-industrial", fuelCost);
        } catch (InventoryRejectedException ex) {
            throw new IndustryRejectedException("NO_MATERIALS", ex.getMessage());
        }
        for (BillOfMaterial output : outputs) {
            inventory.deposit(ownerId, "HANGAR", output.itemId(), output.quantity(), "refine-" + oreItemId);
        }
        byRefineCommand.put(commandId, outputs);
        outbox.append(new IndustryOutboxEvent(
                UUID.randomUUID().toString(),
                commandId,
                facilityId,
                "industry.refine.completed",
                "{\"ore\":\"" + oreItemId + "\"}"
        ));
        return outputs;
    }

    public int jobCountForCommand(String commandId) {
        return byStartCommand.containsKey(commandId) ? 1 : 0;
    }

    private ManufacturingJob requireJob(String jobId) {
        ManufacturingJob job = jobs.get(jobId);
        if (job == null) {
            throw new IndustryRejectedException("NO_JOB", "Job not found");
        }
        return job;
    }

    private boolean hasMaterials(String ownerId, List<BillOfMaterial> required) {
        for (BillOfMaterial bill : required) {
            if (inventory.quantity(ownerId, "HANGAR", bill.itemId()) < bill.quantity()) {
                return false;
            }
        }
        return true;
    }

    private void lockMaterials(String ownerId, List<BillOfMaterial> required) {
        try {
            for (BillOfMaterial bill : required) {
                inventory.withdraw(ownerId, "HANGAR", bill.itemId(), bill.quantity());
            }
        } catch (InventoryRejectedException ex) {
            throw new IndustryRejectedException("NO_MATERIALS", ex.getMessage());
        }
    }

    private static List<BillOfMaterial> materialsFor(BlueprintDefinition definition, int me, int runs) {
        List<BillOfMaterial> result = new ArrayList<>();
        double factor = 1.0 - (me / 100.0);
        for (BillOfMaterial base : definition.baseMaterials()) {
            long qty = Math.max(1L, Math.round(base.quantity() * factor)) * runs;
            result.add(new BillOfMaterial(base.itemId(), qty));
        }
        return result;
    }
}
