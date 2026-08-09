package com.starsea.exploration;

public record ScanResult(
        String signatureId,
        String pilotId,
        int progressPercent,
        SignatureType revealedType,
        String warpCoordinates,
        String commandId
) {
}
