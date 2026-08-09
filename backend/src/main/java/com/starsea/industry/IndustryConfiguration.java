package com.starsea.industry;

import com.starsea.inventory.InMemoryInventoryLedger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class IndustryConfiguration {
    @Bean
    BlueprintCatalog blueprintCatalog() {
        return IndustrySeed.catalog();
    }

    @Bean
    InMemoryIndustryOutbox industryOutbox() {
        return new InMemoryIndustryOutbox();
    }

    @Bean
    BlueprintResearchService blueprintResearchService(InMemoryInventoryLedger inventory, BlueprintCatalog catalog) {
        return new BlueprintResearchService(inventory, catalog);
    }

    @Bean
    ManufacturingJobService manufacturingJobService(
            InMemoryInventoryLedger inventory,
            BlueprintCatalog catalog,
            BlueprintResearchService blueprints,
            InMemoryIndustryOutbox outbox
    ) {
        return new ManufacturingJobService(inventory, catalog, blueprints, outbox);
    }

    @Bean
    MiningCycleService miningCycleService(InMemoryInventoryLedger inventory) {
        return new MiningCycleService(inventory, IndustrySeed.belts());
    }

    @Bean
    InventionJobService inventionJobService(InMemoryInventoryLedger inventory) {
        return new InventionJobService(inventory, InventionCatalog.p0());
    }
}
