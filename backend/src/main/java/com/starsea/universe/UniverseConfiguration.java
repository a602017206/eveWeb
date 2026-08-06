package com.starsea.universe;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class UniverseConfiguration {
    @Bean
    InMemoryUniverseCatalog universeCatalog() {
        return new InMemoryUniverseCatalog(UniverseSeed.catalog());
    }

    @Bean
    UniverseQueryService universeQueryService(InMemoryUniverseCatalog universeCatalog) {
        return new UniverseQueryService(universeCatalog);
    }
}
