package com.starsea.structure.hull;

import com.starsea.structure.reinforcement.ReinforcementCampaignService;
import com.starsea.structure.service.FuelDegradationService;
import com.starsea.structure.service.ServiceModuleService;
import com.starsea.structure.service.StructureAclService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class StructureHullConfiguration {
    @Bean
    StructureAnchorService structureAnchorService() {
        return new StructureAnchorService(StructureSeed.catalog());
    }

    @Bean
    ServiceModuleService serviceModuleService(StructureAnchorService anchors) {
        return new ServiceModuleService(anchors);
    }

    @Bean
    FuelDegradationService fuelDegradationService(
            StructureAnchorService anchors,
            ServiceModuleService services
    ) {
        return new FuelDegradationService(anchors, services);
    }

    @Bean
    StructureAclService structureAclService(StructureAnchorService anchors) {
        return new StructureAclService(anchors);
    }

    @Bean
    ReinforcementCampaignService reinforcementCampaignService(
            StructureAnchorService anchors,
            ServiceModuleService services,
            StructureAclService acl
    ) {
        return new ReinforcementCampaignService(anchors, services, acl);
    }
}
