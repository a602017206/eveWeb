package com.starsea.exploration;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.industry.InventionJobService;
import com.starsea.industry.InventionOutcome;
import com.starsea.industry.InventionResult;
import com.starsea.progression.TrainingEntry;
import com.starsea.progression.TrainingQueueService;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/exploration")
class ExplorationController {
    private final ScanProgressService scans;
    private final SiteHackService hacks;
    private final TrainingQueueService training;
    private final InventionJobService invention;
    private final InMemoryInventoryLedger inventory;

    ExplorationController(
            ScanProgressService scans,
            SiteHackService hacks,
            TrainingQueueService training,
            InventionJobService invention,
            InMemoryInventoryLedger inventory
    ) {
        this.scans = scans;
        this.hacks = hacks;
        this.training = training;
        this.invention = invention;
        this.inventory = inventory;
    }

    @GetMapping("/signatures")
    Map<String, Object> signatures() {
        return Map.of(
                "seeded", new String[] {"sig-data-01", "sig-relic-01"},
                "note", "Coordinates withheld until full scan by the same pilot"
        );
    }

    @PostMapping("/scan")
    ScanResult scan(@RequestBody ScanRequest request) {
        return scans.scan(
                request.pilotId(),
                request.signatureId(),
                request.probeStrength() <= 0 ? 40 : request.probeStrength(),
                request.hullTypeId() == null ? "hull-frigate-yaohuan-01" : request.hullTypeId(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/hack")
    HackResult hack(@RequestBody HackRequest request) {
        HackResult result = hacks.hack(request.pilotId(), request.signatureId(), commandId(request.commandId()));
        inventory.deposit(request.pilotId(), "HANGAR", result.lootItemId(), result.lootQuantity(), null);
        return result;
    }

    @PostMapping("/demo/scout")
    Map<String, Object> demoScout(@RequestBody(required = false) DemoRequest request) {
        String pilot = request == null || request.pilotId() == null ? "local-pilot" : request.pilotId();
        String prefix = request == null || request.commandId() == null
                ? UUID.randomUUID().toString()
                : request.commandId();

        TrainingEntry trained;
        if (training.level(pilot, "skill.probe") < 1) {
            trained = training.enqueue(pilot, "skill.probe", 1, prefix + "-train");
            training.completeDue(pilot, Instant.parse("2026-08-07T12:00:00Z"));
        } else {
            trained = new TrainingEntry(
                    "trn-cached",
                    pilot,
                    "skill.probe",
                    1,
                    training.level(pilot, "skill.probe"),
                    Instant.parse("2026-08-07T05:00:00Z"),
                    Instant.parse("2026-08-07T05:01:30Z"),
                    prefix + "-train",
                    true
            );
        }

        ScanResult scan = scans.scan(pilot, "sig-data-01", 30, "hull-explorer-yaohuan-01", prefix + "-scan1");
        ScanResult full = scans.scan(pilot, "sig-data-01", 120, "hull-explorer-yaohuan-01", prefix + "-scan2");
        HackResult hack = hacks.hack(pilot, "sig-data-01", prefix + "-hack");
        inventory.deposit(pilot, "HANGAR", hack.lootItemId(), hack.lootQuantity(), null);

        inventory.deposit(pilot, "HANGAR", "bp-mod-beam-t1-copy", 1, null);
        inventory.deposit(pilot, "HANGAR", "datacore-electronics", 2, null);
        inventory.deposit(pilot, "HANGAR", "relic-fragment", 1, null);
        InventionResult invented = invention.invent(pilot, "inv-beam-t2", 99L, prefix + "-invent");

        return Map.of(
                "trainedSkill", trained.skillId(),
                "skillLevel", training.level(pilot, "skill.probe"),
                "scanProgress", full.progressPercent(),
                "revealedType", full.revealedType().name(),
                "warpCoordinates", full.warpCoordinates() == null ? "" : full.warpCoordinates(),
                "firstRevealAt", scan.progressPercent(),
                "hackLoot", hack.lootItemId(),
                "invention", invented.outcome().name(),
                "t2Blueprint", inventory.quantity(pilot, "HANGAR", "bp-mod-beam-t2"),
                "inventionSuccess", invented.outcome() == InventionOutcome.SUCCESS
        );
    }

    @ExceptionHandler(ExplorationRejectedException.class)
    ProblemDetail explorationRejected(ExplorationRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    private static String commandId(String provided) {
        return provided == null || provided.isBlank() ? UUID.randomUUID().toString() : provided;
    }

    record ScanRequest(String pilotId, String signatureId, int probeStrength, String hullTypeId, String commandId) {
    }

    record HackRequest(String pilotId, String signatureId, String commandId) {
    }

    record DemoRequest(String pilotId, String commandId) {
    }
}
