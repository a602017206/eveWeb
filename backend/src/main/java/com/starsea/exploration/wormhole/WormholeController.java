package com.starsea.exploration.wormhole;

import java.time.Instant;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wormholes")
class WormholeController {
    private final WormholeRefreshService refresh;
    private final WormholeTransitService transit;
    private final PirateLootService pirates;

    WormholeController(
            WormholeRefreshService refresh,
            WormholeTransitService transit,
            PirateLootService pirates
    ) {
        this.refresh = refresh;
        this.transit = transit;
        this.pirates = pirates;
    }

    @GetMapping("/systems")
    Map<String, Object> systems() {
        return Map.of(
                "count", refresh.wormholeSystemCount(),
                "systemIds", refresh.wormholeSystemIds(),
                "sovereigntyEligible", false
        );
    }

    @GetMapping("/entrances")
    List<WormholeEntranceView> entrances(
            @RequestParam String pilotId,
            @RequestParam(required = false) String now
    ) {
        return refresh.publicIndex(pilotId, parseNow(now));
    }

    @PostMapping("/entrances/{entranceId}/discover")
    WormholeEntranceView discover(
            @PathVariable String entranceId,
            @RequestBody DiscoverRequest request
    ) {
        Instant now = parseNow(request.now());
        refresh.discover(request.pilotId(), entranceId, commandId(request.commandId()));
        return refresh.viewForPilot(request.pilotId(), entranceId, now);
    }

    @PostMapping("/entrances/{entranceId}/transit")
    WormholeTransitResult transit(@PathVariable String entranceId, @RequestBody TransitRequest request) {
        return transit.transit(
                request.pilotId(),
                entranceId,
                request.shipMass(),
                commandId(request.commandId()),
                parseNow(request.now())
        );
    }

    @PostMapping("/pirates/boss-kill")
    PirateDropResult bossKill(@RequestBody BossKillRequest request) {
        return pirates.resolveBossKill(
                request.pilotId(),
                request.bossId(),
                request.seed(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/demo/rift")
    Map<String, Object> demoRift(@RequestBody(required = false) DemoRequest request) {
        String pilot = request == null || request.pilotId() == null ? "local-pilot" : request.pilotId();
        String prefix = request == null || request.commandId() == null
                ? UUID.randomUUID().toString()
                : request.commandId();
        Instant now = Instant.parse("2026-08-10T06:00:00Z");
        refresh.refresh(now, 42L);

        WormholeEntrance entrance = refresh.listActiveEntrances(now).getFirst();
        refresh.discover(pilot, entrance.entranceId(), prefix + "-discover");
        WormholeEntranceView view = refresh.viewForPilot(pilot, entrance.entranceId(), now);
        refresh.setRemainingMass(entrance.entranceId(), 500L);
        WormholeTransitResult hop = transit.transit(pilot, entrance.entranceId(), 100L, prefix + "-transit", now);

        WormholeRejectedException sov;
        try {
            refresh.assertSovereigntyAllowed(view.toSystemId().startsWith("wh-")
                    ? view.toSystemId()
                    : refresh.wormholeSystemIds().iterator().next());
            sov = null;
        } catch (WormholeRejectedException ex) {
            sov = ex;
        }

        PirateDropResult drop = pirates.resolveBossKill(
                pilot,
                "npc-pirate-boss-yaohuan-tiechao",
                77L,
                prefix + "-drop"
        );

        return Map.of(
                "activeEntrances", refresh.activeEntranceCount(now),
                "wormholeSystems", refresh.wormholeSystemCount(),
                "discoveredTo", view.toSystemId(),
                "remainingMass", hop.remainingMass(),
                "sovereigntyDenied", sov != null && "SOVEREIGNTY_DENIED".equals(sov.code()),
                "pirateBlueprint", drop.blueprintItemId(),
                "piratePart", drop.partItemId()
        );
    }

    @ExceptionHandler(WormholeRejectedException.class)
    ProblemDetail wormholeRejected(WormholeRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    @ExceptionHandler(PirateRejectedException.class)
    ProblemDetail pirateRejected(PirateRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    private static Instant parseNow(String now) {
        return now == null || now.isBlank() ? Instant.parse("2026-08-10T06:00:00Z") : Instant.parse(now);
    }

    private static String commandId(String provided) {
        return provided == null || provided.isBlank() ? UUID.randomUUID().toString() : provided;
    }

    record DiscoverRequest(String pilotId, String commandId, String now) {
    }

    record TransitRequest(String pilotId, long shipMass, String commandId, String now) {
    }

    record BossKillRequest(String pilotId, String bossId, long seed, String commandId) {
    }

    record DemoRequest(String pilotId, String commandId) {
    }
}
