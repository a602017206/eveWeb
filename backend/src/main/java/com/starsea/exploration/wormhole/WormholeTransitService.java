package com.starsea.exploration.wormhole;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WormholeTransitService {
    private final WormholeRefreshService refresh;
    private final Map<String, WormholeTransitResult> byCommand = new ConcurrentHashMap<>();

    public WormholeTransitService(WormholeRefreshService refresh) {
        this.refresh = refresh;
    }

    public WormholeTransitResult transit(
            String pilotId,
            String entranceId,
            long shipMass,
            String commandId,
            Instant now
    ) {
        WormholeTransitResult cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        WormholeEntrance entrance = refresh.require(entranceId);
        if (!refresh.isActive(entranceId, now)) {
            throw new WormholeRejectedException("COLLAPSED", "Entrance not active");
        }
        if (!refresh.discoveredBy(pilotId, entranceId)) {
            throw new WormholeRejectedException("NOT_DISCOVERED", "Discover entrance before transit");
        }
        if (shipMass > entrance.singleTransitMassCap()) {
            throw new WormholeRejectedException("MASS_CAP", "Ship mass exceeds single transit cap");
        }
        if (!refresh.tryConsumeMass(entranceId, shipMass)) {
            throw new WormholeRejectedException("MASS_BUDGET", "Insufficient remaining mass");
        }
        WormholeTransitResult result = new WormholeTransitResult(
                "wtr-" + UUID.randomUUID(),
                entranceId,
                pilotId,
                entrance.fromSystemId(),
                entrance.toSystemId(),
                shipMass,
                refresh.remainingMass(entranceId),
                commandId
        );
        byCommand.put(commandId, result);
        return result;
    }
}
