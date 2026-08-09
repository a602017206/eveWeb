package com.starsea.exploration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ExplorationConfiguration {
    @Bean
    ScanProgressService scanProgressService() {
        ScanProgressService service = new ScanProgressService();
        service.seedSignature(new Signature("sig-data-01", "sys-border-01", SignatureType.DATA, 40, 0.6));
        service.seedSignature(new Signature("sig-relic-01", "sys-border-01", SignatureType.RELIC, 55, 0.7));
        return service;
    }

    @Bean
    SiteHackService siteHackService(ScanProgressService scans) {
        return new SiteHackService(scans);
    }
}
