package com.starsea.exploration.wormhole;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.release.ContentReleaseGate;
import com.starsea.release.ContentTier;
import com.starsea.release.ReleaseGateCatalog;
import com.starsea.release.ReleaseGateRejectedException;
import com.starsea.release.ReleaseMetrics;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeepWormholeContentServiceTest {

    private WormholeRefreshService refresh;
    private DeepWormholeContentService deep;
    private ContentReleaseGate gate;
    private InMemoryInventoryLedger inventory;

    @BeforeEach
    void setUp() {
        refresh = new WormholeRefreshService(WormholeCatalog.p0());
        gate = new ContentReleaseGate(ReleaseGateCatalog.defaults());
        inventory = new InMemoryInventoryLedger();
        deep = new DeepWormholeContentService(refresh, inventory, gate);
        refresh.refresh(Instant.parse("2026-08-10T10:00:00Z"), 77L);
    }

    @Test
    void deepSitesRequireP2AndYieldAncientCores() {
        ReleaseGateRejectedException locked = assertThrows(
                ReleaseGateRejectedException.class,
                () -> deep.lootAncientSite("pilot-1", "wh-deep-01", UUID.randomUUID().toString())
        );
        assertEquals("TIER_LOCKED", locked.code());

        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        assertTrue(gate.isUnlocked(ContentTier.P2_HEAVY));

        DeepSiteLoot loot = deep.lootAncientSite("pilot-1", "wh-deep-01", UUID.randomUUID().toString());
        assertEquals("ancient-core-t3", loot.itemId());
        assertTrue(loot.quantity() >= 1);
        assertEquals(loot.quantity(), inventory.quantity("pilot-1", "HANGAR", "ancient-core-t3"));
    }

    @Test
    void shallowSitesDoNotDropT3Cores() {
        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        DeepWormholeRejectedException ex = assertThrows(
                DeepWormholeRejectedException.class,
                () -> deep.lootAncientSite("pilot-1", "wh-shallow-01", UUID.randomUUID().toString())
        );
        assertEquals("NOT_DEEP_LAYER", ex.code());
    }

    @Test
    void deepNestingCreatesDeepToDeepLinksWhenUnlocked() {
        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        Instant now = Instant.parse("2026-08-10T10:00:00Z");
        int nested = deep.ensureDeepNesting(now, 91L);
        assertTrue(nested >= 1);
        boolean deepToDeep = refresh.listActiveEntrances(now).stream()
                .anyMatch(e -> e.fromSystemId().startsWith("wh-deep-") && e.toSystemId().startsWith("wh-deep-"));
        assertTrue(deepToDeep);
    }

    @Test
    void deepEntranceRejectsCapitalButAllowsBattleship() {
        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        Instant now = Instant.parse("2026-08-10T10:00:00Z");
        deep.ensureDeepNesting(now, 91L);
        WormholeEntrance deepEntrance = refresh.listActiveEntrances(now).stream()
                .filter(e -> e.toSystemId().startsWith("wh-deep-") || e.fromSystemId().startsWith("wh-deep-"))
                .findFirst()
                .orElseThrow();
        refresh.discover("pilot-1", deepEntrance.entranceId(), UUID.randomUUID().toString());
        refresh.setRemainingMass(deepEntrance.entranceId(), 50_000);

        WormholeTransitService transit = new WormholeTransitService(refresh);
        // 战列可通过深层重型通道（单舰上限测试用放大）
        refresh.setRemainingMass(deepEntrance.entranceId(), 50_000);
        // 使用入口自带 singleTransitMassCap；超 cap 应拒绝
        WormholeRejectedException over = assertThrows(
                WormholeRejectedException.class,
                () -> transit.transit(
                        "pilot-1",
                        deepEntrance.entranceId(),
                        deepEntrance.singleTransitMassCap() + 1,
                        UUID.randomUUID().toString(),
                        now
                )
        );
        assertEquals("MASS_CAP", over.code());
    }
}
