package com.starsea.navigation;

public enum MassBand {
    STABLE,
    DEGRADED,
    CRITICAL,
    COLLAPSING;

    public static MassBand fromRatio(double remainingRatio) {
        if (remainingRatio > 0.50) {
            return STABLE;
        }
        if (remainingRatio > 0.20) {
            return DEGRADED;
        }
        if (remainingRatio > 0.05) {
            return CRITICAL;
        }
        return COLLAPSING;
    }
}
