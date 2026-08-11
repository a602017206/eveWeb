package com.starsea.localspace;

import com.starsea.navigation.InMemoryPilotLocationStore;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public class LocalSpaceService {
    public static final String DEFAULT_SHIP = "local-ship-1";

    private final InMemoryCelestialCatalog catalog;
    private final InMemoryPilotLocationStore locations;
    private final Map<String, PilotLocalState> states = new ConcurrentHashMap<>();

    public LocalSpaceService(InMemoryCelestialCatalog catalog, InMemoryPilotLocationStore locations) {
        this.catalog = catalog;
        this.locations = locations;
    }

    public List<Celestial> listCelestials(String systemId) {
        return catalog.listBySystem(systemId);
    }

    public PilotLocalState requireState(String pilotId) {
        PilotLocalState state = states.get(pilotId);
        if (state == null) {
            throw new LocalSpaceRejectedException("UNKNOWN_PILOT", "Unknown local state: " + pilotId);
        }
        return state;
    }

    public PilotLocalState ensureState(String pilotId, String preferredSystemId) {
        PilotLocalState existing = states.get(pilotId);
        if (existing != null) {
            return existing;
        }
        String systemId = preferredSystemId == null || preferredSystemId.isBlank()
                ? CelestialSeed.HOME_SYSTEM
                : preferredSystemId;
        locations.setLocation(pilotId, systemId);
        return arriveInSystem(pilotId, systemId, DEFAULT_SHIP);
    }

    public PilotLocalState arriveInSystem(String pilotId, String systemId, String activeShipId) {
        Celestial anchor = catalog.findDefaultStation(systemId);
        double x = anchor == null ? 0 : anchor.x() + 20;
        double y = anchor == null ? 0 : anchor.y() + 10;
        String near = anchor == null ? null : anchor.celestialId();
        PilotLocalState state = new PilotLocalState(
                pilotId,
                systemId,
                PilotLocalStatus.IN_SPACE,
                x,
                y,
                near,
                null,
                activeShipId == null ? DEFAULT_SHIP : activeShipId
        );
        states.put(pilotId, state);
        locations.setLocation(pilotId, systemId);
        return state;
    }

    public PilotLocalState warp(String pilotId, String celestialId) {
        PilotLocalState current = requireState(pilotId);
        if (current.status() == PilotLocalStatus.DOCKED) {
            throw new LocalSpaceRejectedException("DOCKED", "Undock before warping");
        }
        Celestial target = catalog.require(celestialId);
        if (!target.systemId().equals(current.systemId())) {
            throw new LocalSpaceRejectedException("WRONG_SYSTEM", "Celestial not in current system");
        }
        // 离散跃迁：直接落到目标附近（WARPING 对客户端可读，权威一步到位）
        double x = target.x() + 18;
        double y = target.y() - 12;
        PilotLocalState next = new PilotLocalState(
                pilotId,
                current.systemId(),
                PilotLocalStatus.IN_SPACE,
                x,
                y,
                target.celestialId(),
                null,
                current.activeShipId()
        );
        states.put(pilotId, next);
        return next;
    }

    public PilotLocalState dock(String pilotId, String celestialId) {
        PilotLocalState current = requireState(pilotId);
        if (current.status() == PilotLocalStatus.DOCKED) {
            return current;
        }
        Celestial target = catalog.require(celestialId);
        if (!target.systemId().equals(current.systemId())) {
            throw new LocalSpaceRejectedException("WRONG_SYSTEM", "Celestial not in current system");
        }
        if (!target.hasService("DOCKING")) {
            throw new LocalSpaceRejectedException("NO_DOCKING", "Target does not offer docking");
        }
        if (distance(current.x(), current.y(), target.x(), target.y()) > CelestialSeed.DOCK_RANGE) {
            throw new LocalSpaceRejectedException("TOO_FAR", "Warp closer before docking");
        }
        String structureId = target.structureId() == null ? target.celestialId() : target.structureId();
        PilotLocalState next = new PilotLocalState(
                pilotId,
                current.systemId(),
                PilotLocalStatus.DOCKED,
                target.x(),
                target.y(),
                target.celestialId(),
                structureId,
                current.activeShipId()
        );
        states.put(pilotId, next);
        return next;
    }

    public PilotLocalState undock(String pilotId) {
        PilotLocalState current = requireState(pilotId);
        if (current.status() != PilotLocalStatus.DOCKED) {
            throw new LocalSpaceRejectedException("NOT_DOCKED", "Pilot is not docked");
        }
        PilotLocalState next = new PilotLocalState(
                pilotId,
                current.systemId(),
                PilotLocalStatus.IN_SPACE,
                current.x() + 22,
                current.y() + 8,
                current.nearCelestialId(),
                null,
                current.activeShipId()
        );
        states.put(pilotId, next);
        return next;
    }

    public boolean inActionRange(String pilotId, String celestialId) {
        PilotLocalState current = requireState(pilotId);
        Celestial target = catalog.require(celestialId);
        if (!target.systemId().equals(current.systemId())) {
            return false;
        }
        return distance(current.x(), current.y(), target.x(), target.y()) <= CelestialSeed.ACTION_RANGE;
    }

    public static String hangarContainer(String structureId) {
        return "HANGAR@" + structureId;
    }

    public static String holdContainer(String shipId) {
        return "HOLD@" + shipId;
    }

    private static double distance(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        return Math.sqrt(dx * dx + dy * dy);
    }
}
