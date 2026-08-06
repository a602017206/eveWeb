package com.starsea.navigation;

import java.util.List;

public record RoutePlan(
        String fromSystemId,
        String toSystemId,
        RouteProfile profile,
        List<String> linkIds,
        List<String> systemIds,
        int hops,
        int fuelCost,
        double averageSecurity
) {
}
