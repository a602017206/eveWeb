package com.starsea.universe;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/universe")
class UniverseController {
    private final UniverseQueryService universeQueryService;

    UniverseController(UniverseQueryService universeQueryService) {
        this.universeQueryService = universeQueryService;
    }

    @GetMapping("/systems")
    SectorView listSystems() {
        return new SectorView("ALL", 0, universeQueryService.listSystems(), universeQueryService.listPublicLinks());
    }

    @GetMapping("/sectors")
    SectorView sector(
            @RequestParam String center,
            @RequestParam(defaultValue = "1") int hops,
            @RequestParam(required = false) String discovered
    ) {
        Set<String> discoveredLinkIds = discovered == null || discovered.isBlank()
                ? Set.of()
                : Arrays.stream(discovered.split(",")).map(String::trim).filter(item -> !item.isEmpty()).collect(Collectors.toSet());
        return universeQueryService.querySector(center, hops, discoveredLinkIds);
    }

    @ExceptionHandler(UnknownSystemException.class)
    ProblemDetail unknownSystem(UnknownSystemException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        detail.setType(java.net.URI.create("urn:starsea:unknown-system"));
        return detail;
    }
}
