package com.starsea.p2;

import com.starsea.exploration.wormhole.DeepSiteLoot;
import com.starsea.exploration.wormhole.DeepWormholeContentService;
import com.starsea.exploration.wormhole.WormholeRefreshService;
import com.starsea.industry.t3.T3AssemblyService;
import com.starsea.industry.t3.T3Catalog;
import com.starsea.industry.t3.T3ParseResult;
import com.starsea.industry.t3.T3RejectedException;
import com.starsea.industry.t3.T3ShipInstance;
import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.release.ContentReleaseGate;
import com.starsea.release.ContentTier;
import com.starsea.release.ReleaseGateRejectedException;
import com.starsea.release.ReleaseMetrics;
import com.starsea.ship.HeavyHullCatalog;
import com.starsea.ship.HeavyHullService;
import com.starsea.ship.HeavyShipRejectedException;
import com.starsea.ship.ShipInstance;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Configuration
class P2Configuration {
    @Bean
    T3AssemblyService t3AssemblyService(InMemoryInventoryLedger inventory, ContentReleaseGate gate) {
        return new T3AssemblyService(inventory, gate, T3Catalog.p0());
    }

    @Bean
    DeepWormholeContentService deepWormholeContentService(
            WormholeRefreshService refresh,
            InMemoryInventoryLedger inventory,
            ContentReleaseGate gate
    ) {
        return new DeepWormholeContentService(refresh, inventory, gate);
    }

    @Bean
    HeavyHullService heavyHullService(ContentReleaseGate gate) {
        return new HeavyHullService(HeavyHullCatalog.p2(), gate);
    }
}

@RestController
@RequestMapping("/api/v1/p2")
class P2Controller {
    private final ContentReleaseGate gate;
    private final DeepWormholeContentService deep;
    private final T3AssemblyService t3;
    private final HeavyHullService heavies;
    private final InMemoryInventoryLedger inventory;

    P2Controller(
            ContentReleaseGate gate,
            DeepWormholeContentService deep,
            T3AssemblyService t3,
            HeavyHullService heavies,
            InMemoryInventoryLedger inventory
    ) {
        this.gate = gate;
        this.deep = deep;
        this.t3 = t3;
        this.heavies = heavies;
        this.inventory = inventory;
    }

    @GetMapping("/heavies")
    Map<String, Object> heavies() {
        return Map.of(
                "p2Unlocked", gate.isUnlocked(ContentTier.P2_HEAVY),
                "available", heavies.listAvailable().stream().map(h -> h.hullId()).toList(),
                "catalogSize", HeavyHullCatalog.p2().size()
        );
    }

    @PostMapping("/demo/escalation")
    Map<String, Object> demo(@RequestBody(required = false) DemoRequest request) {
        String pilot = request == null || request.pilotId() == null ? "local-pilot" : request.pilotId();
        String prefix = request == null || request.commandId() == null
                ? UUID.randomUUID().toString()
                : request.commandId();

        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        Instant now = Instant.parse("2026-08-10T12:00:00Z");
        int nested = deep.ensureDeepNesting(now, 42L);
        DeepSiteLoot loot = deep.lootAncientSite(pilot, "wh-deep-01", prefix + "-loot");

        T3ParseResult parsed = t3.parseAncientCore(pilot, loot.itemId(), prefix + "-parse");
        inventory.deposit(pilot, "HANGAR", "sub-t3-weapon", 1, null);
        inventory.deposit(pilot, "HANGAR", "sub-t3-defense", 1, null);
        inventory.deposit(pilot, "HANGAR", "mat-electronics-t2", 30, null);
        T3ShipInstance ship = t3.assemble(
                pilot,
                parsed.coreBlueprintItemId(),
                List.of("sub-t3-weapon", "sub-t3-defense"),
                prefix + "-assemble"
        );

        ShipInstance heavy = heavies.packageHull(
                pilot,
                "hull-battlecruiser-yaohuan-01",
                Set.of("skill.battlecruiser.yaohuan.1"),
                prefix + "-bc"
        );

        boolean capitalLocked = false;
        try {
            heavies.packageHull(
                    pilot,
                    "hull-carrier-yaohuan-01",
                    Set.of("skill.capital.yaohuan.1"),
                    prefix + "-carrier"
            );
        } catch (ReleaseGateRejectedException ex) {
            capitalLocked = "TIER_LOCKED".equals(ex.code());
        }

        return Map.of(
                "p2Unlocked", gate.isUnlocked(ContentTier.P2_HEAVY),
                "deepNestedLinks", nested,
                "ancientCore", loot.itemId(),
                "t3Hull", ship.hullId(),
                "t3Subsystems", ship.subsystemIds().size(),
                "battlecruiser", heavy.hullId(),
                "battlecruiserMass", heavy.mass(),
                "capitalLocked", capitalLocked
        );
    }

    @ExceptionHandler({
            ReleaseGateRejectedException.class,
            T3RejectedException.class,
            HeavyShipRejectedException.class,
            com.starsea.exploration.wormhole.DeepWormholeRejectedException.class
    })
    ProblemDetail rejected(RuntimeException ex) {
        String code = switch (ex) {
            case ReleaseGateRejectedException e -> e.code();
            case T3RejectedException e -> e.code();
            case HeavyShipRejectedException e -> e.code();
            case com.starsea.exploration.wormhole.DeepWormholeRejectedException e -> e.code();
            default -> "REJECTED";
        };
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", code);
        return detail;
    }

    record DemoRequest(String pilotId, String commandId) {
    }
}
