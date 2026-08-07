package com.starsea.structure.hull;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 建筑本体锚定状态机（P0）：PACKAGED → ANCHORING → ONLINE。
 */
public class StructureAnchorService {
    private final Map<StructureClass, StructureDefinition> catalog;
    private final Map<String, StructureHull> hulls = new ConcurrentHashMap<>();
    private final Map<String, StructureHull> byCommand = new ConcurrentHashMap<>();

    public StructureAnchorService(Map<StructureClass, StructureDefinition> catalog) {
        this.catalog = Map.copyOf(catalog);
    }

    public StructureHull packageHull(String ownerId, StructureClass structureClass, String commandId) {
        StructureHull cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        if (!catalog.containsKey(structureClass)) {
            throw new StructureRejectedException("UNKNOWN_CLASS", "Unknown structure class");
        }
        StructureHull hull = new StructureHull(
                "str-" + UUID.randomUUID(),
                ownerId,
                structureClass,
                StructureStatus.PACKAGED,
                null,
                0,
                Set.of()
        );
        hulls.put(hull.structureId(), hull);
        byCommand.put(commandId, hull);
        return hull;
    }

    public StructureHull beginAnchor(String structureId, String systemId, double security, String commandId) {
        StructureHull cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        StructureHull hull = require(structureId);
        if (hull.status() != StructureStatus.PACKAGED && hull.status() != StructureStatus.IN_TRANSIT) {
            throw new StructureRejectedException("BAD_STATUS", "Cannot anchor from " + hull.status());
        }
        StructureDefinition definition = catalog.get(hull.structureClass());
        validateRegion(definition, systemId, security);
        StructureHull anchoring = hull.anchoring(systemId, security);
        hulls.put(structureId, anchoring);
        byCommand.put(commandId, anchoring);
        return anchoring;
    }

    public StructureHull finishAnchor(String structureId, String commandId) {
        StructureHull cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        StructureHull hull = require(structureId);
        if (hull.status() != StructureStatus.ANCHORING) {
            throw new StructureRejectedException("BAD_STATUS", "Hull is not anchoring");
        }
        StructureDefinition definition = catalog.get(hull.structureClass());
        StructureHull online = hull.online(definition.p0Services());
        hulls.put(structureId, online);
        byCommand.put(commandId, online);
        return online;
    }

    public StructureHull require(String structureId) {
        StructureHull hull = hulls.get(structureId);
        if (hull == null) {
            throw new StructureRejectedException("NO_STRUCTURE", "Structure not found");
        }
        return hull;
    }

    public StructureHull markStatus(String structureId, StructureStatus status) {
        StructureHull current = require(structureId);
        StructureHull updated = current.withStatus(status);
        hulls.put(structureId, updated);
        return updated;
    }

    public int hullCountForCommand(String commandId) {
        return byCommand.containsKey(commandId) ? 1 : 0;
    }

    private static void validateRegion(StructureDefinition definition, String systemId, double security) {
        boolean wormhole = systemId != null && systemId.contains("rift");
        if (wormhole && !definition.allowsWormhole()) {
            throw new StructureRejectedException("REGION_DENIED", "Class denied in wormhole");
        }
        if (!wormhole && security >= 0.5 && !definition.allowsHighSec()) {
            throw new StructureRejectedException("REGION_DENIED", "Class denied in high-sec");
        }
        if (!wormhole && security < 0.5 && security >= 0.0 && !definition.allowsLowSec()) {
            throw new StructureRejectedException("REGION_DENIED", "Class denied in low-sec");
        }
        if (!wormhole && security < 0.0 && !definition.allowsNullSec()) {
            throw new StructureRejectedException("REGION_DENIED", "Class denied in null-sec");
        }
    }
}
