package com.starsea.exploration;

public record HackResult(
        String hackId,
        String signatureId,
        String pilotId,
        SignatureType siteType,
        String lootItemId,
        int lootQuantity,
        String warpCoordinates,
        String commandId
) {
}
