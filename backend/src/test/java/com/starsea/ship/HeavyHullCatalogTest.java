package com.starsea.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.navigation.ShipClass;
import com.starsea.release.ContentReleaseGate;
import com.starsea.release.ContentTier;
import com.starsea.release.ReleaseGateCatalog;
import com.starsea.release.ReleaseGateRejectedException;
import com.starsea.release.ReleaseMetrics;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HeavyHullCatalogTest {

    private ContentReleaseGate gate;
    private HeavyHullService heavies;

    @BeforeEach
    void setUp() {
        gate = new ContentReleaseGate(ReleaseGateCatalog.defaults());
        heavies = new HeavyHullService(HeavyHullCatalog.p2(), gate);
    }

    @Test
    void p2CatalogIncludesBattlecruiserBattleshipAndFreighter() {
        List<HullDefinition> hulls = HeavyHullCatalog.p2();
        assertTrue(hulls.stream().anyMatch(h -> h.shipClass() == ShipClass.BATTLECRUISER));
        assertTrue(hulls.stream().anyMatch(h -> h.shipClass() == ShipClass.BATTLESHIP));
        assertTrue(hulls.stream().anyMatch(h -> "FREIGHTER".equals(h.role())));
        assertEquals(4 * 3, hulls.stream().filter(h -> h.shipClass() == ShipClass.BATTLECRUISER
                || h.shipClass() == ShipClass.BATTLESHIP
                || "FREIGHTER".equals(h.role())).count());
    }

    @Test
    void packagingHeavyHullRequiresP2AndSkills() {
        ReleaseGateRejectedException locked = assertThrows(
                ReleaseGateRejectedException.class,
                () -> heavies.packageHull(
                        "pilot-1",
                        "hull-battlecruiser-yaohuan-01",
                        Set.of("skill.battlecruiser.yaohuan.1"),
                        UUID.randomUUID().toString()
                )
        );
        assertEquals("TIER_LOCKED", locked.code());

        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        assertTrue(gate.isUnlocked(ContentTier.P2_HEAVY));

        HeavyShipRejectedException skills = assertThrows(
                HeavyShipRejectedException.class,
                () -> heavies.packageHull(
                        "pilot-1",
                        "hull-battlecruiser-yaohuan-01",
                        Set.of("skill.frigate.yaohuan.1"),
                        UUID.randomUUID().toString()
                )
        );
        assertEquals("SKILL_REQUIRED", skills.code());

        ShipInstance packaged = heavies.packageHull(
                "pilot-1",
                "hull-battlecruiser-yaohuan-01",
                Set.of("skill.battlecruiser.yaohuan.1"),
                UUID.randomUUID().toString()
        );
        assertEquals(ShipClass.BATTLECRUISER, packaged.shipClass());
        assertTrue(packaged.mass() > 8_000_000);
    }

    @Test
    void capitalHullsRemainP3Locked() {
        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        ReleaseGateRejectedException ex = assertThrows(
                ReleaseGateRejectedException.class,
                () -> heavies.packageHull(
                        "pilot-1",
                        "hull-carrier-yaohuan-01",
                        Set.of("skill.capital.yaohuan.1"),
                        UUID.randomUUID().toString()
                )
        );
        assertEquals("TIER_LOCKED", ex.code());
    }
}
