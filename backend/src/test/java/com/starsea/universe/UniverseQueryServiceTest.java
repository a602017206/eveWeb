package com.starsea.universe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UniverseQueryServiceTest {

    private UniverseQueryService service;

    @BeforeEach
    void setUp() {
        service = new UniverseQueryService(new InMemoryUniverseCatalog(UniverseSeed.catalog()));
    }

    @Test
    void knownUniverseContainsExactlyFortyFourSystems() {
        assertEquals(44, service.listSystems().size());
        assertEquals(8, service.countBySecurityBand(0.8, 1.0));
        assertEquals(8, service.countBySecurityBand(0.5, 0.7));
        assertEquals(10, service.countBySecurityBand(0.1, 0.4));
        assertEquals(18, service.countBySecurityBand(0.0, 0.0));
    }

    @Test
    void seedMarksRequiredContentTags() {
        assertTrue(service.countWithTag("TRADE_HUB") >= 6);
        assertTrue(service.countWithTag("RICH_ORE") >= 8);
        assertTrue(service.countWithTag("HIGH_EXPLORATION") >= 6);
        assertTrue(service.countWithTag("RIFT_WEIGHT") >= 10);
    }

    @Test
    void sectorReturnsOnlyNeighborhoodSystemsAndPublicLinks() {
        SectorView sector = service.querySector("sys-core-01", 1, Set.of());

        assertTrue(sector.systems().stream().anyMatch(system -> system.systemId().equals("sys-core-01")));
        assertTrue(sector.systems().size() > 1);
        assertTrue(sector.systems().size() < 44);
        assertTrue(sector.links().stream().allMatch(link -> link.visibility() == LinkVisibility.PUBLIC));
        assertFalse(sector.links().stream().anyMatch(link -> link.visibility() == LinkVisibility.HIDDEN));
    }

    @Test
    void undiscoveredHiddenLinksAreNotReturned() {
        SectorView withoutDiscovery = service.querySector("sys-core-01", 2, Set.of());
        assertTrue(withoutDiscovery.links().stream().noneMatch(link -> link.linkId().startsWith("link-rift-")));

        SectorView withDiscovery = service.querySector("sys-core-01", 2, Set.of("link-rift-core-low-01"));
        assertTrue(withDiscovery.links().stream().anyMatch(link -> link.linkId().equals("link-rift-core-low-01")));
    }
}
