package com.starsea.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.exploration.ScanProgressService;
import com.starsea.exploration.Signature;
import com.starsea.exploration.SignatureType;
import com.starsea.exploration.SiteHackService;
import com.starsea.exploration.wormhole.PirateCatalog;
import com.starsea.exploration.wormhole.PirateLootService;
import com.starsea.exploration.wormhole.WormholeCatalog;
import com.starsea.exploration.wormhole.WormholeEntrance;
import com.starsea.exploration.wormhole.WormholeRefreshService;
import com.starsea.exploration.wormhole.WormholeTransitService;
import com.starsea.inventory.InMemoryInventoryLedger;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 端到端：扫描→虫洞通行→海盗图纸→制造前置校验。 */
class ExplorationWormholePirateLoopTest {

    @Test
    void scanDiscoverTransitAndPirateBuildPath() {
        Instant now = Instant.parse("2026-08-10T08:00:00Z");
        ScanProgressService scans = new ScanProgressService();
        scans.seedSignature(new Signature("sig-data-01", "sys-border-01", SignatureType.DATA, 40, 0.6));
        SiteHackService hacks = new SiteHackService(scans);
        WormholeRefreshService refresh = new WormholeRefreshService(WormholeCatalog.p0());
        refresh.refresh(now, 42L);
        WormholeTransitService transit = new WormholeTransitService(refresh);
        InMemoryInventoryLedger inventory = new InMemoryInventoryLedger();
        PirateLootService pirates = new PirateLootService(inventory, PirateCatalog.p0());

        String pilot = "pilot-scout";
        String prefix = "e2e-wh-" + UUID.randomUUID();

        scans.scan(pilot, "sig-data-01", 30, "hull-explorer-yaohuan-01", prefix + "-s1");
        var full = scans.scan(pilot, "sig-data-01", 120, "hull-explorer-yaohuan-01", prefix + "-s2");
        assertEquals(100, full.progressPercent());
        var hack = hacks.hack(pilot, "sig-data-01", prefix + "-hack");
        inventory.deposit(pilot, "HANGAR", hack.lootItemId(), hack.lootQuantity(), null);

        WormholeEntrance entrance = refresh.listActiveEntrances(now).getFirst();
        refresh.discover(pilot, entrance.entranceId(), prefix + "-disc");
        refresh.setRemainingMass(entrance.entranceId(), 1_000);
        var hop = transit.transit(pilot, entrance.entranceId(), 100, prefix + "-transit", now);
        assertTrue(hop.remainingMass() < 1_000);

        var drop = pirates.resolveBossKill(pilot, "npc-pirate-boss-yaohuan-tiechao", 77L, prefix + "-drop");
        inventory.deposit(pilot, "HANGAR", "mat-electronics-t1", 40, null);
        var built = pirates.startPirateBuild(
                pilot,
                drop.blueprintItemId(),
                java.util.Set.of("skill.frigate.yaohuan.3", "skill.frigate.tiechao.3"),
                prefix + "-build"
        );
        assertEquals("hull-pirate-hybrid-yt-01", built.outputHullId());
        assertEquals(1, inventory.quantity(pilot, "HANGAR", "hull-pirate-hybrid-yt-01"));
    }
}
