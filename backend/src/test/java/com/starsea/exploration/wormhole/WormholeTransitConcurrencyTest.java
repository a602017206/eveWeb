package com.starsea.exploration.wormhole;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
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

class WormholeTransitConcurrencyTest {

    private WormholeRefreshService refresh;
    private WormholeTransitService transit;

    @BeforeEach
    void setUp() {
        refresh = new WormholeRefreshService(WormholeCatalog.p0());
        Instant now = Instant.parse("2026-08-10T05:00:00Z");
        refresh.refresh(now, 21L);
        transit = new WormholeTransitService(refresh);
    }

    @Test
    void concurrentTransitsNeverOversellMassBudget() throws Exception {
        Instant now = Instant.parse("2026-08-10T05:00:00Z");
        WormholeEntrance entrance = refresh.listActiveEntrances(now).getFirst();
        refresh.discover("pilot-lead", entrance.entranceId(), UUID.randomUUID().toString());
        refresh.setRemainingMass(entrance.entranceId(), 1_000L);

        int threads = 20;
        long shipMass = 100L;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger rejects = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final String pilotId = "pilot-" + i;
            refresh.discover(pilotId, entrance.entranceId(), UUID.randomUUID().toString());
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    transit.transit(pilotId, entrance.entranceId(), shipMass, UUID.randomUUID().toString(), now);
                    successes.incrementAndGet();
                } catch (WormholeRejectedException ex) {
                    rejects.incrementAndGet();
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
        assertEquals(10, rejects.get());
        assertEquals(0L, refresh.remainingMass(entrance.entranceId()));
        assertTrue(refresh.isCollapsed(entrance.entranceId()) || refresh.remainingMass(entrance.entranceId()) == 0L);
    }

    @Test
    void oversizeShipRejectedWithoutConsumingMass() {
        Instant now = Instant.parse("2026-08-10T05:00:00Z");
        WormholeEntrance entrance = refresh.listActiveEntrances(now).getFirst();
        refresh.discover("pilot-1", entrance.entranceId(), UUID.randomUUID().toString());
        refresh.setRemainingMass(entrance.entranceId(), 5_000L);
        long before = refresh.remainingMass(entrance.entranceId());

        WormholeRejectedException ex = org.junit.jupiter.api.Assertions.assertThrows(
                WormholeRejectedException.class,
                () -> transit.transit("pilot-1", entrance.entranceId(), entrance.singleTransitMassCap() + 1, UUID.randomUUID().toString(), now)
        );
        assertEquals("MASS_CAP", ex.code());
        assertEquals(before, refresh.remainingMass(entrance.entranceId()));
    }
}
