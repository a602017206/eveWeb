package com.starsea.localspace;

public record PilotLocalState(
        String pilotId,
        String systemId,
        PilotLocalStatus status,
        double x,
        double y,
        String nearCelestialId,
        String dockedStructureId,
        String activeShipId
) {
}
