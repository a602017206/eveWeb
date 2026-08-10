package com.starsea.exploration.wormhole;

public record DeepSiteLoot(
        String systemId,
        String itemId,
        long quantity,
        String commandId
) {
}
