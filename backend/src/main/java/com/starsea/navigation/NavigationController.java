package com.starsea.navigation;

import com.starsea.universe.InMemoryUniverseCatalog;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/navigation")
class NavigationController {
    private final TransitCommandService transitCommandService;
    private final RoutePlannerService routePlannerService;
    private final CrimeResponseService crimeResponseService;
    private final InMemoryTransitMassLedger massLedger;
    private final InMemoryPilotLocationStore locations;
    private final InMemoryUniverseCatalog catalog;

    NavigationController(
            TransitCommandService transitCommandService,
            RoutePlannerService routePlannerService,
            CrimeResponseService crimeResponseService,
            InMemoryTransitMassLedger massLedger,
            InMemoryPilotLocationStore locations,
            InMemoryUniverseCatalog catalog
    ) {
        this.transitCommandService = transitCommandService;
        this.routePlannerService = routePlannerService;
        this.crimeResponseService = crimeResponseService;
        this.massLedger = massLedger;
        this.locations = locations;
        this.catalog = catalog;
    }

    @GetMapping("/routes")
    RoutePlan route(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam(defaultValue = "FASTEST") RouteProfile profile,
            @RequestParam(required = false) String discovered
    ) {
        return routePlannerService.plan(from, to, profile, parseDiscovered(discovered));
    }

    @GetMapping("/links/{linkId}/mass")
    Map<String, Object> massStatus(@org.springframework.web.bind.annotation.PathVariable String linkId) {
        catalog.requireLink(linkId);
        long remaining = massLedger.remainingMass(linkId);
        long capacity = massLedger.capacity(linkId);
        return Map.of(
                "linkId", linkId,
                "remainingMass", remaining,
                "capacity", capacity,
                "ratio", capacity == 0 ? 0.0 : remaining / (double) capacity,
                "band", massLedger.band(linkId).name()
        );
    }

    @GetMapping("/pilots/{pilotId}/location")
    Map<String, String> location(@org.springframework.web.bind.annotation.PathVariable String pilotId) {
        return Map.of("pilotId", pilotId, "systemId", locations.requireLocation(pilotId));
    }

    @PostMapping("/pilots/{pilotId}/location")
    Map<String, String> setLocation(
            @org.springframework.web.bind.annotation.PathVariable String pilotId,
            @RequestBody LocationRequest request
    ) {
        catalog.requireSystem(request.systemId());
        locations.setLocation(pilotId, request.systemId());
        return Map.of("pilotId", pilotId, "systemId", request.systemId());
    }

    @PostMapping("/transit")
    TransitResult transit(@RequestBody TransitRequest request) {
        return transitCommandService.transit(
                request.pilotId(),
                request.linkId(),
                new ShipTransitProfile(request.shipClass(), request.mass(), request.fuelUnits())
        );
    }

    @PostMapping("/crime")
    CrimeEvent crime(@RequestBody CrimeRequest request) {
        return crimeResponseService.report(request.systemId(), request.action(), request.actorPilotId());
    }

    @ExceptionHandler(TransitRejectedException.class)
    ProblemDetail rejected(TransitRejectedException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        detail.setType(java.net.URI.create("urn:starsea:transit-rejected"));
        detail.setProperty("code", exception.code());
        return detail;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    private static Set<String> parseDiscovered(String discovered) {
        if (discovered == null || discovered.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(discovered.split(",")).map(String::trim).filter(item -> !item.isEmpty()).collect(Collectors.toSet());
    }

    record LocationRequest(String systemId) {
    }

    record TransitRequest(String pilotId, String linkId, ShipClass shipClass, long mass, int fuelUnits) {
    }

    record CrimeRequest(String systemId, String action, String actorPilotId) {
    }
}
