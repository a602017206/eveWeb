package com.starsea.sovereignty;

import com.starsea.industry.planetary.PlanetaryCatalog;
import com.starsea.industry.planetary.PlanetaryLogisticsService;
import com.starsea.industry.planetary.PlanetaryRejectedException;
import com.starsea.industry.planetary.UplinkResult;
import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Configuration
class SovereigntyConfiguration {
    @Bean
    SovereigntyClaimService sovereigntyClaimService() {
        return new SovereigntyClaimService(SovereigntyCatalog.p0());
    }

    @Bean
    PlanetaryLogisticsService planetaryLogisticsService(InMemoryInventoryLedger inventory) {
        PlanetaryLogisticsService service = new PlanetaryLogisticsService(inventory, PlanetaryCatalog.p0());
        service.registerExtractor("ext-null-01", "sys-null-01", "planet-null-01-a", 1_000);
        service.setOrbitalLinkOnline("ext-null-01", true);
        return service;
    }
}

@RestController
@RequestMapping("/api/v1/sovereignty")
class SovereigntyController {
    private final SovereigntyClaimService sovereignty;
    private final PlanetaryLogisticsService planetary;

    SovereigntyController(SovereigntyClaimService sovereignty, PlanetaryLogisticsService planetary) {
        this.sovereignty = sovereignty;
        this.planetary = planetary;
    }

    @PostMapping("/survey")
    Map<String, Object> survey(@RequestBody FleetSystemRequest request) {
        sovereignty.completeSurvey(request.fleetId(), request.systemId(), commandId(request.commandId()));
        return Map.of("fleetId", request.fleetId(), "systemId", request.systemId(), "surveyed", true);
    }

    @PostMapping("/claim")
    SovereigntyClaim claim(@RequestBody FleetSystemRequest request) {
        return sovereignty.claim(request.fleetId(), request.systemId(), commandId(request.commandId()));
    }

    @PostMapping("/planetary/uplink")
    UplinkResult uplink(@RequestBody UplinkRequest request) {
        return planetary.uplink(
                request.ownerId(),
                request.extractorId(),
                request.quantity(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/demo/claim")
    Map<String, Object> demo(@RequestBody(required = false) DemoRequest request) {
        String fleet = request == null || request.fleetId() == null ? "local-fleet" : request.fleetId();
        String prefix = request == null || request.commandId() == null
                ? UUID.randomUUID().toString()
                : request.commandId();

        SovereigntyClaim claim;
        try {
            sovereignty.completeSurvey(fleet, "sys-null-01", prefix + "-survey");
            claim = sovereignty.claim(fleet, "sys-null-01", prefix + "-claim");
        } catch (SovereigntyRejectedException ex) {
            if (!"ALREADY_CLAIMED".equals(ex.code())) {
                throw ex;
            }
            claim = sovereignty.require("sys-null-01");
        }
        sovereignty.depositMaintenance("sys-null-01", 2, prefix + "-maint");
        MaintenanceTickResult tick = sovereignty.tickMaintenance("sys-null-01", 1);

        UplinkResult uplink;
        try {
            uplink = planetary.uplink(fleet, "ext-null-01", 25, prefix + "-uplink");
        } catch (PlanetaryRejectedException ex) {
            // 池耗尽时仍返回演示摘要
            uplink = new UplinkResult("ext-null-01", fleet, "mat-planetary-industrial", 0, planetary.remaining("ext-null-01"), prefix + "-uplink");
        }

        boolean wormholeDenied = false;
        try {
            sovereignty.claim(fleet, "wh-shallow-01", prefix + "-wh");
        } catch (SovereigntyRejectedException ex) {
            wormholeDenied = "SOVEREIGNTY_DENIED".equals(ex.code());
        }

        return Map.of(
                "systemId", claim.systemId(),
                "status", claim.status().name(),
                "maintenancePhase", tick.phase().name(),
                "grantedIsk", tick.grantedIsk(),
                "uplinkItem", uplink.itemId(),
                "uplinkQty", uplink.quantity(),
                "wormholeDenied", wormholeDenied
        );
    }

    @ExceptionHandler(SovereigntyRejectedException.class)
    ProblemDetail sovereigntyRejected(SovereigntyRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    @ExceptionHandler(PlanetaryRejectedException.class)
    ProblemDetail planetaryRejected(PlanetaryRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    private static String commandId(String provided) {
        return provided == null || provided.isBlank() ? UUID.randomUUID().toString() : provided;
    }

    record FleetSystemRequest(String fleetId, String systemId, String commandId) {
    }

    record UplinkRequest(String ownerId, String extractorId, long quantity, String commandId) {
    }

    record DemoRequest(String fleetId, String commandId) {
    }
}
