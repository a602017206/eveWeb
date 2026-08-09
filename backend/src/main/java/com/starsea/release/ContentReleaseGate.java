package com.starsea.release;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * P2/P3 内容准入：舰损、制造履约、区域贸易、活跃度达标后才解锁。
 */
public class ContentReleaseGate {
    private final Map<ContentTier, TierThreshold> thresholds;
    private final AtomicReference<ReleaseMetrics> metrics = new AtomicReference<>(new ReleaseMetrics(0, 0, 0, 0));

    public ContentReleaseGate(Map<ContentTier, TierThreshold> thresholds) {
        this.thresholds = Map.copyOf(thresholds);
    }

    public void recordMetrics(ReleaseMetrics next) {
        metrics.set(next);
    }

    public boolean isUnlocked(ContentTier tier) {
        if (tier == ContentTier.P0_CORE) {
            return true;
        }
        TierThreshold threshold = thresholds.get(tier);
        if (threshold == null) {
            return false;
        }
        ReleaseMetrics current = metrics.get();
        return current.shipLossBattles() >= threshold.minShipLossBattles()
                && current.manufacturingFulfillmentRate() >= threshold.minManufacturingFulfillmentRate()
                && current.regionalTradeFills() >= threshold.minRegionalTradeFills()
                && current.dailyActivePilots() >= threshold.minDailyActivePilots();
    }

    public void assertUnlocked(ContentTier tier) {
        if (!isUnlocked(tier)) {
            throw new ReleaseGateRejectedException("TIER_LOCKED", "Content tier locked: " + tier.name());
        }
    }

    public ReleaseMetrics currentMetrics() {
        return metrics.get();
    }
}
