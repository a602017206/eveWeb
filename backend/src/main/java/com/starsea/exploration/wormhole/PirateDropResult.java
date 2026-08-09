package com.starsea.exploration.wormhole;

public record PirateDropResult(
        String dropId,
        String bossId,
        String blueprintItemId,
        String partItemId,
        String commandId
) {
}
