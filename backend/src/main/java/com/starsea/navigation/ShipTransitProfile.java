package com.starsea.navigation;

public record ShipTransitProfile(ShipClass shipClass, long mass, int fuelUnits) {
    public ShipTransitProfile {
        if (mass <= 0) {
            throw new IllegalArgumentException("mass must be positive");
        }
        if (fuelUnits < 0) {
            throw new IllegalArgumentException("fuelUnits must be non-negative");
        }
    }
}
