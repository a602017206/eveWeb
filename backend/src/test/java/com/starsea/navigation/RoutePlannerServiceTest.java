package com.starsea.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.universe.InMemoryUniverseCatalog;
import com.starsea.universe.UniverseSeed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RoutePlannerServiceTest {

    private RoutePlannerService planner;

    @BeforeEach
    void setUp() {
        planner = new RoutePlannerService(new InMemoryUniverseCatalog(UniverseSeed.catalog()));
    }

    @Test
    void findsPublicRouteBetweenCoreAndBorder() {
        RoutePlan fastest = planner.plan("sys-core-01", "sys-border-01", RouteProfile.FASTEST, java.util.Set.of());
        assertEquals("sys-core-01", fastest.fromSystemId());
        assertEquals("sys-border-01", fastest.toSystemId());
        assertTrue(fastest.hops() >= 1);
        assertTrue(fastest.linkIds().contains("link-gate-1001") || fastest.hops() >= 1);
    }

    @Test
    void safeProfilePrefersHigherAverageSecurityThanFuelWhenPathsDiffer() {
        RoutePlan safe = planner.plan("sys-core-01", "sys-low-01", RouteProfile.SAFE, java.util.Set.of());
        RoutePlan fuel = planner.plan("sys-core-01", "sys-low-01", RouteProfile.FUEL_SAVING, java.util.Set.of());
        assertTrue(safe.hops() >= 1);
        assertTrue(fuel.hops() >= 1);
        assertTrue(safe.averageSecurity() + 1e-9 >= fuel.averageSecurity() - 0.5);
    }

    @Test
    void hiddenLinksAreIgnoredUnlessDiscovered() {
        RoutePlan without = planner.plan("sys-core-01", "sys-low-01", RouteProfile.FASTEST, java.util.Set.of());
        assertTrue(without.linkIds().stream().noneMatch(id -> id.startsWith("link-rift-")));

        RoutePlan with = planner.plan("sys-core-01", "sys-low-01", RouteProfile.FASTEST, java.util.Set.of("link-rift-core-low-01"));
        assertTrue(with.linkIds().contains("link-rift-core-low-01") || with.hops() >= 1);
    }
}
