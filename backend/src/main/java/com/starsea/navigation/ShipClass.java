package com.starsea.navigation;

public enum ShipClass {
    FRIGATE,
    DESTROYER,
    CRUISER,
    BATTLECRUISER,
    BATTLESHIP,
    CAPITAL;

    boolean withinCap(String shipClassCap) {
        ShipClass cap = fromCap(shipClassCap);
        return ordinal() <= cap.ordinal();
    }

    static ShipClass fromCap(String shipClassCap) {
        return switch (shipClassCap) {
            case "FRIGATE" -> FRIGATE;
            case "DESTROYER" -> DESTROYER;
            case "CRUISER" -> CRUISER;
            case "BATTLECRUISER" -> BATTLECRUISER;
            case "BATTLESHIP" -> BATTLESHIP;
            case "CAPITAL", "STRATEGIC" -> CAPITAL;
            default -> BATTLESHIP;
        };
    }
}
