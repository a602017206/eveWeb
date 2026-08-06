package com.starsea.navigation;

import com.starsea.universe.InMemoryUniverseCatalog;
import com.starsea.universe.LinkVisibility;
import com.starsea.universe.SystemDefinition;
import com.starsea.universe.TransitLinkDefinition;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

public class RoutePlannerService {
    private static final int FUEL_PER_HOP = 5;

    private final InMemoryUniverseCatalog catalog;

    public RoutePlannerService(InMemoryUniverseCatalog catalog) {
        this.catalog = catalog;
    }

    public RoutePlan plan(String fromSystemId, String toSystemId, RouteProfile profile, Set<String> discoveredLinkIds) {
        catalog.requireSystem(fromSystemId);
        catalog.requireSystem(toSystemId);
        if (fromSystemId.equals(toSystemId)) {
            return new RoutePlan(fromSystemId, toSystemId, profile, List.of(), List.of(fromSystemId), 0, 0, catalog.requireSystem(fromSystemId).security());
        }

        Map<String, ScoredNode> best = new HashMap<>();
        PriorityQueue<ScoredNode> queue = new PriorityQueue<>(Comparator.comparingDouble(ScoredNode::score));
        ScoredNode start = new ScoredNode(fromSystemId, 0, 0.0, 0.0, null, null);
        queue.add(start);
        best.put(fromSystemId, start);

        while (!queue.isEmpty()) {
            ScoredNode current = queue.poll();
            if (!Objects.equals(best.get(current.systemId()), current)) {
                continue;
            }
            if (current.systemId().equals(toSystemId)) {
                return toPlan(fromSystemId, toSystemId, profile, current);
            }
            for (TransitLinkDefinition link : catalog.listLinks()) {
                if (!isVisible(link, discoveredLinkIds)) {
                    continue;
                }
                String next = otherEnd(link, current.systemId());
                if (next == null) {
                    continue;
                }
                SystemDefinition nextSystem = catalog.requireSystem(next);
                double stepCost = stepCost(profile, nextSystem);
                double nextScore = current.score() + stepCost;
                double securitySum = current.securitySum() + nextSystem.security();
                ScoredNode candidate = new ScoredNode(next, current.hops() + 1, nextScore, securitySum, current, link.linkId());
                ScoredNode existing = best.get(next);
                if (existing == null || candidate.score() + 1e-9 < existing.score()) {
                    best.put(next, candidate);
                    queue.add(candidate);
                }
            }
        }
        throw new TransitRejectedException("NO_ROUTE", "No public route from " + fromSystemId + " to " + toSystemId);
    }

    private RoutePlan toPlan(String from, String to, RouteProfile profile, ScoredNode end) {
        List<String> links = new ArrayList<>();
        List<String> systems = new ArrayList<>();
        ScoredNode cursor = end;
        while (cursor != null) {
            systems.add(cursor.systemId());
            if (cursor.viaLinkId() != null) {
                links.add(cursor.viaLinkId());
            }
            cursor = cursor.previous();
        }
        Collections.reverse(systems);
        Collections.reverse(links);
        int hops = links.size();
        double averageSecurity = hops == 0
                ? catalog.requireSystem(from).security()
                : end.securitySum() / hops;
        return new RoutePlan(from, to, profile, List.copyOf(links), List.copyOf(systems), hops, hops * FUEL_PER_HOP, averageSecurity);
    }

    private static double stepCost(RouteProfile profile, SystemDefinition nextSystem) {
        return switch (profile) {
            case FASTEST -> 1.0;
            case FUEL_SAVING -> 1.0;
            case SAFE -> 1.0 + (1.0 - nextSystem.security()) * 4.0;
        };
    }

    private static boolean isVisible(TransitLinkDefinition link, Set<String> discoveredLinkIds) {
        return link.visibility() == LinkVisibility.PUBLIC
                || (discoveredLinkIds != null && discoveredLinkIds.contains(link.linkId()));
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

    private record ScoredNode(
            String systemId,
            int hops,
            double score,
            double securitySum,
            ScoredNode previous,
            String viaLinkId
    ) {
    }
}
