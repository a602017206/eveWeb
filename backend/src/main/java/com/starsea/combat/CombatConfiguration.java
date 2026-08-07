package com.starsea.combat;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CombatConfiguration {
    @Bean
    CombatResolutionService combatResolutionService() {
        return new CombatResolutionService();
    }

    @Bean
    CombatLogFormatter combatLogFormatter() {
        return new CombatLogFormatter();
    }
}
