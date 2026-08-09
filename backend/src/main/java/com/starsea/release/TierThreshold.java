package com.starsea.release;

public record TierThreshold(
        ContentTier tier,
        int minShipLossBattles,
        double minManufacturingFulfillmentRate,
        int minRegionalTradeFills,
        int minDailyActivePilots
) {
}
