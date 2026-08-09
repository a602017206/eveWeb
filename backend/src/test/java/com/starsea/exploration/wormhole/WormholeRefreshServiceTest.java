package com.starsea.exploration.wormhole;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WormholeRefreshServiceTest {

    private WormholeRefreshService service;

    @BeforeEach
    void setUp() {
        service = new WormholeRefreshService(WormholeCatalog.p0());
    }

    @Test
    void refreshKeepsActiveEntranceCountBetween18And30() {
        Instant now = Instant.parse("2026-08-10T04:00:00Z");
        service.refresh(now, 42L);
        int active = service.activeEntranceCount(now);
        assertTrue(active >= 18 && active <= 30, "active=" + active);

        service.refresh(now.plusSeconds(86_400), 99L);
        int again = service.activeEntranceCount(now.plusSeconds(86_400));
        assertTrue(again >= 18 && again <= 30, "active=" + again);
    }

    @Test
    void wormholeSystemsHaveMultipleExitsAndMayNest() {
        Instant now = Instant.parse("2026-08-10T04:00:00Z");
        service.refresh(now, 7L);

        assertEquals(10, service.wormholeSystemCount());
        List<WormholeEntrance> shallow = service.entrancesForSystem("wh-shallow-01", now);
        assertTrue(shallow.size() >= 2, "shallow must have multiple exits");

        boolean hasNested = service.listActiveEntrances(now).stream()
                .anyMatch(e -> e.fromSystemId().startsWith("wh-") && e.toSystemId().startsWith("wh-"));
        assertTrue(hasNested, "expected wormhole↔wormhole nested link");
    }

    @Test
    void collapseRemovesEntranceButKeepsAnchoredStructures() {
        Instant now = Instant.parse("2026-08-10T04:00:00Z");
        service.refresh(now, 11L);
        WormholeEntrance entrance = service.listActiveEntrances(now).getFirst();
        service.recordAnchoredStructure(entrance.toSystemId(), "str-wh-outpost-1");

        service.collapse(entrance.entranceId(), now.plusSeconds(10));
        assertFalse(service.isActive(entrance.entranceId(), now.plusSeconds(10)));
        assertTrue(service.anchoredStructures(entrance.toSystemId()).contains("str-wh-outpost-1"));
    }

    @Test
    void undiscoveredEntranceDoesNotLeakDestination() {
        Instant now = Instant.parse("2026-08-10T04:00:00Z");
        service.refresh(now, 13L);
        WormholeEntrance hidden = service.listActiveEntrances(now).getFirst();

        WormholeRejectedException ex = assertThrows(
                WormholeRejectedException.class,
                () -> service.viewForPilot("pilot-stranger", hidden.entranceId(), now)
        );
        assertEquals("NOT_DISCOVERED", ex.code());

        service.discover("pilot-scout", hidden.entranceId(), UUID.randomUUID().toString());
        WormholeEntranceView view = service.viewForPilot("pilot-scout", hidden.entranceId(), now);
        assertEquals(hidden.toSystemId(), view.toSystemId());
        assertEquals(hidden.fromSystemId(), view.fromSystemId());
    }

    @Test
    void sovereigntyClaimRejectedInWormholeSystems() {
        Instant now = Instant.parse("2026-08-10T04:00:00Z");
        service.refresh(now, 3L);
        Set<String> wormholes = service.wormholeSystemIds();
        assertEquals(10, wormholes.size());

        WormholeRejectedException ex = assertThrows(
                WormholeRejectedException.class,
                () -> service.assertSovereigntyAllowed(wormholes.iterator().next())
        );
        assertEquals("SOVEREIGNTY_DENIED", ex.code());
    }

    @Test
    void publicIndexNeverExposesUndiscoveredDestinations() {
        Instant now = Instant.parse("2026-08-10T04:00:00Z");
        service.refresh(now, 5L);
        List<String> leaked = service.publicIndex("pilot-new", now).stream()
                .map(WormholeEntranceView::toSystemId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toList());
        assertTrue(leaked.isEmpty(), "public index must hide destinations: " + leaked);
    }
}
