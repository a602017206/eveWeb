package com.starsea.industry.planetary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlanetaryLogisticsTest {

    private InMemoryInventoryLedger inventory;
    private PlanetaryLogisticsService logistics;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        logistics = new PlanetaryLogisticsService(inventory, PlanetaryCatalog.p0());
        logistics.registerExtractor("ext-null-01", "sys-null-01", "planet-null-01-a", 1_000);
        logistics.setOrbitalLinkOnline("ext-null-01", true);
    }

    @Test
    void uplinkRejectedWithoutOrbitalLogistics() {
        logistics.setOrbitalLinkOnline("ext-null-01", false);
        PlanetaryRejectedException ex = assertThrows(
                PlanetaryRejectedException.class,
                () -> logistics.uplink("fleet-1", "ext-null-01", 50, UUID.randomUUID().toString())
        );
        assertEquals("NO_ORBITAL_LINK", ex.code());
        assertEquals(1_000, logistics.remaining("ext-null-01"));
    }

    @Test
    void concurrentUplinkDoesNotOversellPool() throws Exception {
        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final String owner = "fleet-" + i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    logistics.uplink(owner, "ext-null-01", 100, UUID.randomUUID().toString());
                    successes.incrementAndGet();
                } catch (PlanetaryRejectedException ignored) {
                    // budget exhausted
                }
                return null;
            }));
        }

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        for (Future<?> future : futures) {
            future.get(5, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(10, successes.get());
        assertEquals(0, logistics.remaining("ext-null-01"));
        long total = 0;
        for (int i = 0; i < threads; i++) {
            total += inventory.quantity("fleet-" + i, "HANGAR", "mat-planetary-industrial");
        }
        assertEquals(1_000, total);
    }

    @Test
    void sameCommandIdDoesNotDoubleUplink() {
        String commandId = UUID.randomUUID().toString();
        logistics.uplink("fleet-1", "ext-null-01", 40, commandId);
        logistics.uplink("fleet-1", "ext-null-01", 40, commandId);
        assertEquals(40, inventory.quantity("fleet-1", "HANGAR", "mat-planetary-industrial"));
        assertEquals(960, logistics.remaining("ext-null-01"));
    }
}
