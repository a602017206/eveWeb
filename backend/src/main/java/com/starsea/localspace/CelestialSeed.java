package com.starsea.localspace;

import java.util.ArrayList;
import java.util.List;

/** 为演示星系播种行星、矿带、公共站与星门；其余星系仅生成星门占位。 */
public final class CelestialSeed {
    public static final String HOME_SYSTEM = "sys-core-01";
    public static final String HOME_STATION_STRUCTURE = "station-core-01";
    public static final String HOME_STATION_CELESTIAL = "cel-station-sys-core-01";
    public static final double DOCK_RANGE = 35.0;
    public static final double ACTION_RANGE = 40.0;

    private CelestialSeed() {
    }

    public static List<Celestial> seedHomeAndNeighbors() {
        List<Celestial> all = new ArrayList<>();
        all.addAll(seedCore01());
        all.addAll(seedBorder01());
        all.addAll(seedLow01());
        all.add(gate("sys-null-01", 0, 120, "sys-far-01", "link-gate-1004"));
        all.add(station("sys-null-01", 40, 0));
        all.add(gate("sys-far-01", 0, 120, "sys-null-01", "link-gate-1004"));
        all.add(station("sys-far-01", 40, 0));
        for (String systemId : List.of("sys-core-02", "sys-core-03", "sys-core-04")) {
            all.add(gate(systemId, 0, 120, null, null));
            all.add(station(systemId, 40, 0));
        }
        return List.copyOf(all);
    }

    private static List<Celestial> seedCore01() {
        String sys = HOME_SYSTEM;
        return List.of(
                planet(sys, "01", "local.celestial.planet.harbor", -120, -40),
                planet(sys, "02", "local.celestial.planet.mist", 90, -90),
                belt(sys, "01", "local.celestial.belt.silicon", "belt-silicon-01", -60, 80),
                belt(sys, "02", "local.celestial.belt.core", "belt-core-01", 110, 50),
                new Celestial(
                        HOME_STATION_CELESTIAL,
                        sys,
                        CelestialKind.STATION,
                        "local.celestial.station.harbor",
                        0,
                        0,
                        HOME_STATION_STRUCTURE,
                        null,
                        null,
                        null,
                        List.of("DOCKING", "WAREHOUSE", "MARKET", "REFINERY", "ASSEMBLY")
                ),
                gate(sys, 0, 140, "sys-border-01", "link-gate-1001")
        );
    }

    private static List<Celestial> seedBorder01() {
        String sys = "sys-border-01";
        return List.of(
                planet(sys, "01", "local.celestial.planet.border", -80, 20),
                belt(sys, "01", "local.celestial.belt.sparse", "belt-sparse-01", 70, -50),
                station(sys, 10, 10),
                gate(sys, -20, 130, "sys-low-01", "link-gate-1002")
        );
    }

    private static List<Celestial> seedLow01() {
        String sys = "sys-low-01";
        return List.of(
                planet(sys, "01", "local.celestial.planet.ash", 40, -70),
                belt(sys, "01", "local.celestial.belt.volatile", null, -90, 40),
                station(sys, -10, 5),
                gate(sys, 30, 125, "sys-null-01", "link-gate-1003")
        );
    }

    private static Celestial planet(String systemId, String suffix, String nameKey, double x, double y) {
        return new Celestial(
                "cel-planet-" + systemId + "-" + suffix,
                systemId,
                CelestialKind.PLANET,
                nameKey,
                x,
                y,
                null,
                null,
                null,
                null,
                List.of()
        );
    }

    private static Celestial belt(String systemId, String suffix, String nameKey, String nodeId, double x, double y) {
        return new Celestial(
                "cel-belt-" + systemId + "-" + suffix,
                systemId,
                CelestialKind.BELT,
                nameKey,
                x,
                y,
                null,
                nodeId,
                null,
                null,
                List.of("MINING", "HOSTILES")
        );
    }

    private static Celestial station(String systemId, double x, double y) {
        String structureId = "station-" + systemId.replace("sys-", "");
        return new Celestial(
                "cel-station-" + systemId,
                systemId,
                CelestialKind.STATION,
                "local.celestial.station.public",
                x,
                y,
                structureId,
                null,
                null,
                null,
                List.of("DOCKING", "WAREHOUSE", "MARKET")
        );
    }

    private static Celestial gate(String systemId, double x, double y, String targetSystemId, String linkId) {
        return new Celestial(
                "cel-gate-" + systemId,
                systemId,
                CelestialKind.GATE,
                "local.celestial.gate.main",
                x,
                y,
                null,
                null,
                targetSystemId,
                linkId,
                List.of("JUMP")
        );
    }
}
