package com.starsea.localspace;

import java.util.List;

public record Celestial(
        String celestialId,
        String systemId,
        CelestialKind kind,
        String nameKey,
        double x,
        double y,
        String structureId,
        String resourceNodeId,
        String targetSystemId,
        String linkId,
        List<String> services
) {
    public boolean hasService(String service) {
        return services != null && services.contains(service);
    }
}
