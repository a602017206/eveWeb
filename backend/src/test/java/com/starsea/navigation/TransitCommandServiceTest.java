package com.starsea.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.universe.InMemoryUniverseCatalog;
import com.starsea.universe.UniverseSeed;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransitCommandServiceTest {

    private TransitCommandService service;
    private InMemoryTransitMassLedger ledger;
    private InMemoryPilotLocationStore locations;

    @BeforeEach
    void setUp() {
        var catalog = new InMemoryUniverseCatalog(UniverseSeed.catalog());
        ledger = new InMemoryTransitMassLedger(catalog);
        locations = new InMemoryPilotLocationStore();
        locations.setLocation("pilot-1", "sys-core-01");
        service = new TransitCommandService(catalog, ledger, locations);
    }

    @Test
    void rejectsOversizedShipClassWithoutConsumingMass() {
        long before = ledger.remainingMass("link-gate-1001");
        ShipTransitProfile capital = new ShipTransitProfile(ShipClass.CAPITAL, 1_000_000L, 100);

        assertThrows(TransitRejectedException.class,
                () -> service.transit("pilot-1", "link-gate-1001", capital));

        assertEquals(before, ledger.remainingMass("link-gate-1001"));
        assertEquals("sys-core-01", locations.requireLocation("pilot-1"));
    }

    @Test
    void rejectsSingleJumpAboveMassCapWithoutConsumingBudget() {
        long before = ledger.remainingMass("link-gate-1001");
        ShipTransitProfile heavy = new ShipTransitProfile(ShipClass.BATTLESHIP, 60_000_000L, 100);

        TransitRejectedException error = assertThrows(TransitRejectedException.class,
                () -> service.transit("pilot-1", "link-gate-1001", heavy));

        assertEquals("MASS_CAP", error.code());
        assertEquals(before, ledger.remainingMass("link-gate-1001"));
    }

    @Test
    void successfulTransitConsumesMassAndMovesPilot() {
        ShipTransitProfile cruiser = new ShipTransitProfile(ShipClass.CRUISER, 8_000_000L, 40);
        TransitResult result = service.transit("pilot-1", "link-gate-1001", cruiser);

        assertEquals("sys-border-01", result.toSystemId());
        assertEquals("sys-border-01", locations.requireLocation("pilot-1"));
        assertEquals(50_000_000L - 8_000_000L, ledger.remainingMass("link-gate-1001"));
        assertEquals(MassBand.STABLE, result.massBand());
    }

    @Test
    void concurrentTransitsDoNotOversellRemainingMass() throws Exception {
        ledger.replaceRemaining("link-gate-1001", 20_000_000L);
        ShipTransitProfile profile = new ShipTransitProfile(ShipClass.CRUISER, 8_000_000L, 20);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        try (var executor = Executors.newFixedThreadPool(8)) {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                String pilotId = "pilot-c-" + i;
                locations.setLocation(pilotId, "sys-core-01");
                tasks.add(() -> {
                    try {
                        service.transit(pilotId, "link-gate-1001", profile);
                        accepted.incrementAndGet();
                    } catch (TransitRejectedException exception) {
                        rejected.incrementAndGet();
                    }
                    return null;
                });
            }
            for (Future<Void> future : executor.invokeAll(tasks)) {
                future.get();
            }
        }

        assertEquals(2, accepted.get());
        assertEquals(6, rejected.get());
        assertEquals(4_000_000L, ledger.remainingMass("link-gate-1001"));
        assertTrue(ledger.remainingMass("link-gate-1001") >= 0);
    }

    @Test
    void massBandReflectsFiftyTwentyFiveThresholds() {
        assertEquals(MassBand.STABLE, MassBand.fromRatio(0.80));
        assertEquals(MassBand.DEGRADED, MassBand.fromRatio(0.40));
        assertEquals(MassBand.CRITICAL, MassBand.fromRatio(0.10));
        assertEquals(MassBand.COLLAPSING, MassBand.fromRatio(0.04));
    }
}
