package com.starsea.structure.service;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureHull;
import com.starsea.structure.hull.StructureServiceType;
import com.starsea.structure.reinforcement.ReinforcementCampaign;
import com.starsea.structure.reinforcement.ReinforcementCampaignService;
import com.starsea.structure.reinforcement.ReinforcementRejectedException;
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
@RequestMapping("/api/v1/structures")
class StructureOpsController {
    private final StructureAnchorService anchors;
    private final ServiceModuleService services;
    private final FuelDegradationService fuel;
    private final ReinforcementCampaignService campaigns;
    private final StructureAclService acl;

    StructureOpsController(
            StructureAnchorService anchors,
            ServiceModuleService services,
            FuelDegradationService fuel,
            ReinforcementCampaignService campaigns,
            StructureAclService acl
    ) {
        this.anchors = anchors;
        this.services = services;
        this.fuel = fuel;
        this.campaigns = campaigns;
        this.acl = acl;
    }

    @PostMapping("/{structureId}/services")
    InstalledService install(@PathVariable String structureId, @RequestBody InstallRequest request) {
        return services.install(structureId, request.serviceType(), commandId(request.commandId()));
    }

    @GetMapping("/{structureId}/services")
    List<InstalledService> listServices(@PathVariable String structureId) {
        anchors.require(structureId);
        return services.listForStructure(structureId);
    }

    @PostMapping("/services/{instanceId}/destroy")
    InstalledService destroy(@PathVariable String instanceId, @RequestBody CommandRequest request) {
        return services.destroyService(instanceId, commandId(request.commandId()));
    }

    @PostMapping("/{structureId}/fuel")
    Map<String, Object> depositFuel(@PathVariable String structureId, @RequestBody FuelRequest request) {
        long remaining = fuel.depositFuel(structureId, request.amount(), commandId(request.commandId()));
        return Map.of("structureId", structureId, "fuel", remaining);
    }

    @PostMapping("/{structureId}/fuel/tick")
    List<InstalledService> tickFuel(@PathVariable String structureId, @RequestBody TickRequest request) {
        return fuel.tickHours(structureId, request.hours() <= 0 ? 1 : request.hours());
    }

    @PostMapping("/{structureId}/damage")
    ReinforcementCampaign damage(@PathVariable String structureId, @RequestBody DamageRequest request) {
        return campaigns.applyDamage(
                structureId,
                request.layer(),
                request.amount(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/{structureId}/reinforcement/armor-window")
    ReinforcementCampaign armorWindow(@PathVariable String structureId, @RequestBody CommandRequest request) {
        return campaigns.openArmorWindow(structureId, commandId(request.commandId()));
    }

    @PostMapping("/{structureId}/reinforcement/structure-window")
    ReinforcementCampaign structureWindow(@PathVariable String structureId, @RequestBody CommandRequest request) {
        return campaigns.openStructureWindow(structureId, commandId(request.commandId()));
    }

    @PostMapping("/demo/ops")
    Map<String, Object> demoOps(@RequestBody(required = false) DemoOpsRequest request) {
        String owner = request == null || request.ownerId() == null ? "local-pilot" : request.ownerId();
        String prefix = request == null || request.commandId() == null
                ? UUID.randomUUID().toString()
                : request.commandId();

        StructureHull hull = anchors.packageHull(owner, com.starsea.structure.hull.StructureClass.STANDARD, prefix + "-pkg");
        anchors.beginAnchor(hull.structureId(), "sys-border-01", 0.2, prefix + "-anc");
        StructureHull online = anchors.finishAnchor(hull.structureId(), prefix + "-on");
        acl.ensureOwner(online.structureId(), owner);
        fuel.depositFuel(online.structureId(), 40, prefix + "-fuel");
        services.install(online.structureId(), StructureServiceType.WAREHOUSE, prefix + "-wh");
        services.install(online.structureId(), StructureServiceType.COMPONENT, prefix + "-comp");
        InstalledService shipyard = services.install(online.structureId(), StructureServiceType.SHIPYARD, prefix + "-yard");
        campaigns.applyDamage(online.structureId(), "shield", 20_000, prefix + "-shield");
        InstalledService shipyardAfter = services.require(shipyard.instanceId());

        return Map.of(
                "structureId", online.structureId(),
                "hullStatus", anchors.require(online.structureId()).status().name(),
                "shipyardStatus", shipyardAfter.status().name(),
                "services", services.listForStructure(online.structureId()),
                "fuel", fuel.fuelRemaining(online.structureId())
        );
    }

    @ExceptionHandler(ServiceRejectedException.class)
    ProblemDetail serviceRejected(ServiceRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    @ExceptionHandler(ReinforcementRejectedException.class)
    ProblemDetail reinforcementRejected(ReinforcementRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    private static String commandId(String provided) {
        return provided == null || provided.isBlank() ? UUID.randomUUID().toString() : provided;
    }

    record InstallRequest(StructureServiceType serviceType, String commandId) {
    }

    record CommandRequest(String commandId) {
    }

    record FuelRequest(long amount, String commandId) {
    }

    record TickRequest(int hours) {
    }

    record DamageRequest(String layer, long amount, String commandId) {
    }

    record DemoOpsRequest(String ownerId, String commandId) {
    }
}
