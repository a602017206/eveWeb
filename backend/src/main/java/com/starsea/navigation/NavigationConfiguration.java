package com.starsea.navigation;

import com.starsea.localspace.LocalSpaceService;
import com.starsea.universe.InMemoryUniverseCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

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
            InMemoryPilotLocationStore locations,
            @Lazy LocalSpaceService localSpace
    ) {
        return new TransitCommandService(catalog, ledger, locations, localSpace);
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
