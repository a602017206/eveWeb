package com.starsea.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.universe.InMemoryUniverseCatalog;
import com.starsea.universe.UniverseSeed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CrimeResponseServiceTest {

    private CrimeResponseService service;

    @BeforeEach
    void setUp() {
        service = new CrimeResponseService(new InMemoryUniverseCatalog(UniverseSeed.catalog()));
    }

    @Test
    void highSecAttackSchedulesPoliceWithinFourToTenSeconds() {
        CrimeEvent event = service.report("sys-core-01", "ATTACK", "pilot-raider");
        assertEquals("POLICE", event.responseForce());
        assertTrue(event.responseSeconds() >= 4 && event.responseSeconds() <= 10);
    }

    @Test
    void borderHighSecUsesTenToTwentyFiveSecondWindow() {
        CrimeEvent event = service.report("sys-border-01", "ATTACK", "pilot-raider");
        assertTrue(event.responseSeconds() >= 10 && event.responseSeconds() <= 25);
    }

    @Test
    void lowSecUsesPatrolWindow() {
        CrimeEvent event = service.report("sys-low-01", "ATTACK", "pilot-raider");
        assertEquals("PATROL", event.responseForce());
        assertTrue(event.responseSeconds() >= 30 && event.responseSeconds() <= 90);
    }

    @Test
    void nullSecHasNoEmpireResponse() {
        CrimeEvent event = service.report("sys-null-01", "ATTACK", "pilot-raider");
        assertEquals("NONE", event.responseForce());
        assertEquals(0, event.responseSeconds());
    }

    @Test
    void unknownSystemIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.report("sys-missing", "ATTACK", "pilot-raider"));
    }
}
