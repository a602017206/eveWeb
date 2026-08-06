package com.starsea.universe;

import java.util.List;
import java.util.Set;

public class UniverseQueryService {
    private final InMemoryUniverseCatalog catalog;

    UniverseQueryService(InMemoryUniverseCatalog catalog) {
        this.catalog = catalog;
    }

    List<SystemDefinition> listSystems() {
        return catalog.listSystems();
    }

    List<TransitLinkDefinition> listPublicLinks() {
        return catalog.listLinks().stream()
                .filter(link -> link.visibility() == LinkVisibility.PUBLIC)
                .toList();
    }

    long countBySecurityBand(double minInclusive, double maxInclusive) {
        return catalog.listSystems().stream()
                .filter(system -> system.security() + 1e-9 >= minInclusive && system.security() - 1e-9 <= maxInclusive)
                .count();
    }

    long countWithTag(String tag) {
        return catalog.listSystems().stream()
                .filter(system -> system.tags().contains(tag))
                .count();
    }

    SectorView querySector(String centerSystemId, int hops, Set<String> discoveredLinkIds) {
        int safeHops = Math.max(0, Math.min(hops, 4));
        return catalog.querySector(centerSystemId, safeHops, discoveredLinkIds == null ? Set.of() : discoveredLinkIds);
    }
}
