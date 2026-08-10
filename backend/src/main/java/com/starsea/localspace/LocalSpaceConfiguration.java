package com.starsea.localspace;

import com.starsea.navigation.InMemoryPilotLocationStore;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Configuration
class LocalSpaceConfiguration {
    @Bean
    InMemoryCelestialCatalog celestialCatalog() {
        InMemoryCelestialCatalog catalog = new InMemoryCelestialCatalog();
        catalog.putAll(CelestialSeed.seedHomeAndNeighbors());
        return catalog;
    }

    @Bean
    LocalSpaceService localSpaceService(InMemoryCelestialCatalog catalog, InMemoryPilotLocationStore locations) {
        return new LocalSpaceService(catalog, locations);
    }
}

@RestController
@RequestMapping("/api/v1/local-space")
class LocalSpaceController {
    private final LocalSpaceService localSpace;

    LocalSpaceController(LocalSpaceService localSpace) {
        this.localSpace = localSpace;
    }

    @GetMapping("/systems/{systemId}/celestials")
    List<Celestial> celestials(@PathVariable String systemId) {
        return localSpace.listCelestials(systemId);
    }

    @GetMapping("/pilots/{pilotId}/state")
    PilotLocalState state(
            @PathVariable String pilotId,
            @RequestParam(required = false) String systemId
    ) {
        return localSpace.ensureState(pilotId, systemId);
    }

    @PostMapping("/pilots/{pilotId}/warp")
    PilotLocalState warp(@PathVariable String pilotId, @RequestBody WarpRequest request) {
        localSpace.ensureState(pilotId, null);
        return localSpace.warp(pilotId, request.celestialId());
    }

    @PostMapping("/pilots/{pilotId}/dock")
    PilotLocalState dock(@PathVariable String pilotId, @RequestBody DockRequest request) {
        localSpace.ensureState(pilotId, null);
        return localSpace.dock(pilotId, request.celestialId());
    }

    @PostMapping("/pilots/{pilotId}/undock")
    PilotLocalState undock(@PathVariable String pilotId) {
        return localSpace.undock(pilotId);
    }

    @ExceptionHandler(LocalSpaceRejectedException.class)
    ProblemDetail rejected(LocalSpaceRejectedException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        detail.setType(java.net.URI.create("urn:starsea:local-space-rejected"));
        detail.setProperty("code", exception.code());
        return detail;
    }

    record WarpRequest(String celestialId) {
    }

    record DockRequest(String celestialId) {
    }
}
