package com.starsea.navigation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryPilotLocationStore {
    private final Map<String, String> locationByPilotId = new ConcurrentHashMap<>();

    public void setLocation(String pilotId, String systemId) {
        locationByPilotId.put(pilotId, systemId);
    }

    public String requireLocation(String pilotId) {
        String systemId = locationByPilotId.get(pilotId);
        if (systemId == null) {
            throw new TransitRejectedException("UNKNOWN_PILOT", "Unknown pilot location: " + pilotId);
        }
        return systemId;
    }
}
