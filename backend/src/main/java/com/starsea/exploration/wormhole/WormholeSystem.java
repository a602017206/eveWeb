package com.starsea.exploration.wormhole;

public record WormholeSystem(
        String systemId,
        WormholeLayer layer,
        String nameKey,
        boolean sovereigntyEligible
) {
}
