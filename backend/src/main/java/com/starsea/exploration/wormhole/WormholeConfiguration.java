package com.starsea.exploration.wormhole;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class WormholeConfiguration {
    @Bean
    WormholeRefreshService wormholeRefreshService() {
        WormholeRefreshService service = new WormholeRefreshService(WormholeCatalog.p0());
        service.refresh(Instant.parse("2026-08-10T00:00:00Z"), 20260810L);
        return service;
    }

    @Bean
    WormholeTransitService wormholeTransitService(WormholeRefreshService refresh) {
        return new WormholeTransitService(refresh);
    }

    @Bean
    PirateLootService pirateLootService(InMemoryInventoryLedger inventory) {
        return new PirateLootService(inventory, PirateCatalog.p0());
    }
}
