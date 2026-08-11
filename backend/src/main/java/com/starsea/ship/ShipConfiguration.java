package com.starsea.ship;

import com.starsea.inventory.InMemoryInventoryLedger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ShipConfiguration {
    @Bean
    ShipAssetCatalog shipAssetCatalog() {
        return ShipSeed.catalog();
    }

    @Bean
    InMemoryInventoryLedger inventoryLedger() {
        return new InMemoryInventoryLedger();
    }

    @Bean
    ShipFittingService shipFittingService(ShipAssetCatalog catalog, InMemoryInventoryLedger ledger) {
        return new ShipFittingService(catalog, ledger);
    }

    @Bean
    StarterKitService starterKitService(InMemoryInventoryLedger ledger) {
        return new StarterKitService(ledger);
    }
}
