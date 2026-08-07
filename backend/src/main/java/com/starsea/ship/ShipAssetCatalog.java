package com.starsea.ship;

import java.util.List;

public record ShipAssetCatalog(List<HullDefinition> hulls, List<ModuleDefinition> modules) {
    public HullDefinition requireHull(String hullId) {
        return hulls.stream()
                .filter(hull -> hull.hullId().equals(hullId))
                .findFirst()
                .orElseThrow(() -> new FittingRejectedException("UNKNOWN_HULL", "Unknown hull: " + hullId));
    }

    public ModuleDefinition requireModule(String moduleId) {
        return modules.stream()
                .filter(module -> module.moduleId().equals(moduleId))
                .findFirst()
                .orElseThrow(() -> new FittingRejectedException("UNKNOWN_MODULE", "Unknown module: " + moduleId));
    }
}
