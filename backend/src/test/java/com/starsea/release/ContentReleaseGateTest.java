package com.starsea.release;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ContentReleaseGateTest {

    @Test
    void p2AndP3BlockedUntilThresholdsMet() {
        ContentReleaseGate gate = new ContentReleaseGate(ReleaseGateCatalog.defaults());
        ReleaseGateRejectedException p2 = assertThrows(
                ReleaseGateRejectedException.class,
                () -> gate.assertUnlocked(ContentTier.P2_HEAVY)
        );
        assertEquals("TIER_LOCKED", p2.code());

        gate.recordMetrics(new ReleaseMetrics(10, 0.5, 20, 40));
        ReleaseGateRejectedException still = assertThrows(
                ReleaseGateRejectedException.class,
                () -> gate.assertUnlocked(ContentTier.P2_HEAVY)
        );
        assertEquals("TIER_LOCKED", still.code());

        gate.recordMetrics(new ReleaseMetrics(120, 0.92, 80, 200));
        assertTrue(gate.isUnlocked(ContentTier.P2_HEAVY));
        assertThrows(ReleaseGateRejectedException.class, () -> gate.assertUnlocked(ContentTier.P3_CAPITAL));

        gate.recordMetrics(new ReleaseMetrics(320, 0.96, 220, 520));
        assertTrue(gate.isUnlocked(ContentTier.P3_CAPITAL));
    }
}
