package com.starsea.industry;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/industry")
class IndustryController {
    private final BlueprintCatalog catalog;
    private final BlueprintResearchService blueprints;
    private final ManufacturingJobService jobs;
    private final MiningCycleService mining;
    private final InventionJobService invention;
    private final InMemoryInventoryLedger inventory;
    private final InMemoryIndustryOutbox outbox;

    IndustryController(
            BlueprintCatalog catalog,
            BlueprintResearchService blueprints,
            ManufacturingJobService jobs,
            MiningCycleService mining,
            InventionJobService invention,
            InMemoryInventoryLedger inventory,
            InMemoryIndustryOutbox outbox
    ) {
        this.catalog = catalog;
        this.blueprints = blueprints;
        this.jobs = jobs;
        this.mining = mining;
        this.invention = invention;
        this.inventory = inventory;
        this.outbox = outbox;
    }

    @GetMapping("/blueprints")
    Collection<BlueprintDefinition> blueprintTypes() {
        return catalog.all();
    }

    @GetMapping("/nodes")
    List<ResourceNode> nodes() {
        return IndustrySeed.belts().stream()
                .map(seed -> {
                    ResourceNode live = mining.node(seed.nodeId());
                    return live == null ? seed : live;
                })
                .toList();
    }

    @PostMapping("/blueprints/originals")
    BlueprintInstance registerOriginal(@RequestBody OriginalRequest request) {
        return blueprints.registerOriginal(request.ownerId(), request.blueprintTypeId());
    }

    @PostMapping("/blueprints/{instanceId}/research-me")
    BlueprintInstance researchMe(@PathVariable String instanceId, @RequestBody ResearchRequest request) {
        return blueprints.researchMe(
                request.ownerId(),
                instanceId,
                request.levels() <= 0 ? 1 : request.levels(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/blueprints/{instanceId}/research-te")
    BlueprintInstance researchTe(@PathVariable String instanceId, @RequestBody ResearchRequest request) {
        return blueprints.researchTe(
                request.ownerId(),
                instanceId,
                request.levels() <= 0 ? 1 : request.levels(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/blueprints/{instanceId}/copy")
    BlueprintInstance copy(@PathVariable String instanceId, @RequestBody CopyRequest request) {
        return blueprints.copy(request.ownerId(), instanceId, request.runs(), commandId(request.commandId()));
    }

    @PostMapping("/facilities")
    Map<String, Object> registerFacility(@RequestBody FacilityRequest request) {
        jobs.registerFacility(request.facilityId(), request.type());
        return Map.of("facilityId", request.facilityId(), "type", request.type().name());
    }

    @PostMapping("/jobs/start")
    ManufacturingJob start(@RequestBody StartJobRequest request) {
        return jobs.start(
                request.ownerId(),
                request.blueprintInstanceId(),
                request.facilityId(),
                request.runs() <= 0 ? 1 : request.runs(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/jobs/{jobId}/pause")
    ManufacturingJob pause(@PathVariable String jobId) {
        return jobs.pause(jobId);
    }

    @PostMapping("/jobs/{jobId}/complete")
    ManufacturingJob complete(@PathVariable String jobId) {
        return jobs.complete(jobId);
    }

    @PostMapping("/jobs/{jobId}/claim")
    ManufacturingJob claim(@PathVariable String jobId, @RequestBody ClaimRequest request) {
        return jobs.claim(jobId, commandId(request.commandId()));
    }

    @PostMapping("/refine")
    List<BillOfMaterial> refine(@RequestBody RefineRequest request) {
        return jobs.refine(
                request.ownerId(),
                request.facilityId(),
                request.oreItemId(),
                request.oreQuantity(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/mining/cycle")
    MiningCycleResult miningCycle(@RequestBody MiningRequest request) {
        return mining.cycle(
                request.ownerId(),
                request.nodeId(),
                request.containerId() == null ? "HOLD" : request.containerId(),
                request.cycles() <= 0 ? 1 : request.cycles(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/invent")
    InventionResult invent(@RequestBody InventRequest request) {
        return invention.invent(
                request.ownerId(),
                request.recipeId(),
                request.seed(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/demo/pipeline")
    Map<String, Object> demoPipeline(@RequestBody(required = false) DemoRequest request) {
        String ownerId = request == null || request.ownerId() == null ? "local-pilot" : request.ownerId();
        String commandPrefix = request == null || request.commandId() == null
                ? UUID.randomUUID().toString()
                : request.commandId();

        jobs.registerFacility("station-core-01", FacilityType.REFINERY);
        jobs.registerFacility("station-core-01-assembly", FacilityType.ASSEMBLY);

        MiningCycleResult mined = mining.cycle(ownerId, "belt-core-01", "HOLD", 1, commandPrefix + "-mine");
        inventory.transfer(ownerId, "HOLD", "HANGAR", mined.oreItemId(), mined.quantity());
        inventory.deposit(ownerId, "HANGAR", "fuel-industrial", IndustrySeed.refineFuelCost(mined.quantity()), null);
        List<BillOfMaterial> refined = jobs.refine(
                ownerId,
                "station-core-01",
                mined.oreItemId(),
                mined.quantity(),
                commandPrefix + "-refine"
        );
        inventory.deposit(ownerId, "HANGAR", "mat-electronics-t1", 20, null);
        BlueprintInstance bp = blueprints.registerOriginal(ownerId, "bp-mod-beam-t1");
        ManufacturingJob job = jobs.start(
                ownerId,
                bp.instanceId(),
                "station-core-01-assembly",
                1,
                commandPrefix + "-start"
        );
        jobs.complete(job.jobId());
        ManufacturingJob claimed = jobs.claim(job.jobId(), commandPrefix + "-claim");

        return Map.of(
                "mined", mined,
                "refined", refined,
                "job", claimed,
                "hangarBeam", inventory.quantity(ownerId, "HANGAR", "mod-beam-t1"),
                "outboxEvents", outbox.events().size()
        );
    }

    @ExceptionHandler(IndustryRejectedException.class)
    ProblemDetail rejected(IndustryRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    private static String commandId(String provided) {
        return provided == null || provided.isBlank() ? UUID.randomUUID().toString() : provided;
    }

    record OriginalRequest(String ownerId, String blueprintTypeId) {
    }

    record ResearchRequest(String ownerId, int levels, String commandId) {
    }

    record CopyRequest(String ownerId, int runs, String commandId) {
    }

    record FacilityRequest(String facilityId, FacilityType type) {
    }

    record StartJobRequest(String ownerId, String blueprintInstanceId, String facilityId, int runs, String commandId) {
    }

    record ClaimRequest(String commandId) {
    }

    record RefineRequest(String ownerId, String facilityId, String oreItemId, long oreQuantity, String commandId) {
    }

    record MiningRequest(String ownerId, String nodeId, String containerId, int cycles, String commandId) {
    }

    record DemoRequest(String ownerId, String commandId) {
    }

    record InventRequest(String ownerId, String recipeId, long seed, String commandId) {
    }
}
