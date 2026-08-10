package com.starsea.localspace;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 按星系索引的天体目录（内存权威）。 */
public final class InMemoryCelestialCatalog {
    private final Map<String, List<Celestial>> bySystem = new ConcurrentHashMap<>();
    private final Map<String, Celestial> byId = new ConcurrentHashMap<>();

    public void putAll(List<Celestial> celestials) {
        for (Celestial celestial : celestials) {
            byId.put(celestial.celestialId(), celestial);
            bySystem.computeIfAbsent(celestial.systemId(), ignored -> new ArrayList<>()).add(celestial);
        }
    }

    public List<Celestial> listBySystem(String systemId) {
        return List.copyOf(bySystem.getOrDefault(systemId, List.of()));
    }

    public Celestial require(String celestialId) {
        Celestial celestial = byId.get(celestialId);
        if (celestial == null) {
            throw new LocalSpaceRejectedException("UNKNOWN_CELESTIAL", "Unknown celestial: " + celestialId);
        }
        return celestial;
    }

    public Celestial findDefaultStation(String systemId) {
        return listBySystem(systemId).stream()
                .filter(c -> c.kind() == CelestialKind.STATION || c.kind() == CelestialKind.STRUCTURE)
                .filter(c -> c.hasService("DOCKING"))
                .findFirst()
                .orElse(listBySystem(systemId).stream().findFirst().orElse(null));
    }
}
