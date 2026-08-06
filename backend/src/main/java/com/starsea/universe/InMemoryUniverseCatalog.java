package com.starsea.universe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

final class InMemoryUniverseCatalog {
    private final Map<String, SystemDefinition> systemsById;
    private final List<TransitLinkDefinition> links;

    InMemoryUniverseCatalog(UniverseCatalog catalog) {
        Map<String, SystemDefinition> systems = new HashMap<>();
        for (SystemDefinition system : catalog.systems()) {
            systems.put(system.systemId(), system);
        }
        this.systemsById = Map.copyOf(systems);
        this.links = List.copyOf(catalog.links());
    }

    List<SystemDefinition> listSystems() {
        return List.copyOf(systemsById.values());
    }

    List<TransitLinkDefinition> listLinks() {
        return links;
    }

    SystemDefinition requireSystem(String systemId) {
        SystemDefinition system = systemsById.get(systemId);
        if (system == null) {
            throw new UnknownSystemException(systemId);
        }
        return system;
    }

    SectorView querySector(String centerSystemId, int hops, Set<String> discoveredLinkIds) {
        requireSystem(centerSystemId);
        Set<String> visibleSystems = walkNeighborhood(centerSystemId, hops, discoveredLinkIds);
        List<SystemDefinition> systems = visibleSystems.stream()
                .map(systemsById::get)
                .filter(Objects::nonNull)
                .toList();
        List<TransitLinkDefinition> visibleLinks = new ArrayList<>();
        for (TransitLinkDefinition link : links) {
            if (!isLinkVisible(link, discoveredLinkIds)) {
                continue;
            }
            if (visibleSystems.contains(link.fromSystemId()) && visibleSystems.contains(link.toSystemId())) {
                visibleLinks.add(link);
            }
        }
        return new SectorView(centerSystemId, hops, systems, visibleLinks);
    }

    private Set<String> walkNeighborhood(String centerSystemId, int hops, Set<String> discoveredLinkIds) {
        Set<String> visited = new HashSet<>();
        ArrayDeque<HopNode> queue = new ArrayDeque<>();
        queue.add(new HopNode(centerSystemId, 0));
        visited.add(centerSystemId);
        while (!queue.isEmpty()) {
            HopNode current = queue.removeFirst();
            if (current.hops() >= hops) {
                continue;
            }
            for (TransitLinkDefinition link : links) {
                if (!isLinkVisible(link, discoveredLinkIds)) {
                    continue;
                }
                String next = otherEnd(link, current.systemId());
                if (next == null || visited.contains(next)) {
                    continue;
                }
                visited.add(next);
                queue.add(new HopNode(next, current.hops() + 1));
            }
        }
        return visited;
    }

    private static boolean isLinkVisible(TransitLinkDefinition link, Set<String> discoveredLinkIds) {
        return link.visibility() == LinkVisibility.PUBLIC || discoveredLinkIds.contains(link.linkId());
    }

    private static String otherEnd(TransitLinkDefinition link, String systemId) {
        if (link.fromSystemId().equals(systemId)) {
            return link.toSystemId();
        }
        if (link.toSystemId().equals(systemId)) {
            return link.fromSystemId();
        }
        return null;
    }

    private record HopNode(String systemId, int hops) {
    }
}
