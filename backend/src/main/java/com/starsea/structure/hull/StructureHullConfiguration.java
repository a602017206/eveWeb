package com.starsea.structure.hull;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class StructureHullConfiguration {
    @Bean
    StructureAnchorService structureAnchorService() {
        return new StructureAnchorService(StructureSeed.catalog());
    }
}
