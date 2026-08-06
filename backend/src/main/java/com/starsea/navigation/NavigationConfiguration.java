package com.starsea.navigation;

import com.starsea.universe.InMemoryUniverseCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class NavigationConfiguration {
    @Bean
    InMemoryTransitMassLedger transitMassLedger(InMemoryUniverseCatalog catalog) {
        return new InMemoryTransitMassLedger(catalog);
    }

    @Bean
    InMemoryPilotLocationStore pilotLocationStore() {
        return new InMemoryPilotLocationStore();
    }

    @Bean
    TransitCommandService transitCommandService(
            InMemoryUniverseCatalog catalog,
            InMemoryTransitMassLedger ledger,
            InMemoryPilotLocationStore locations
    ) {
        return new TransitCommandService(catalog, ledger, locations);
    }

    @Bean
    RoutePlannerService routePlannerService(InMemoryUniverseCatalog catalog) {
        return new RoutePlannerService(catalog);
    }

    @Bean
    CrimeResponseService crimeResponseService(InMemoryUniverseCatalog catalog) {
        return new CrimeResponseService(catalog);
    }
}
