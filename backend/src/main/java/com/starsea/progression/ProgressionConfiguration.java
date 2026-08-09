package com.starsea.progression;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ProgressionConfiguration {
    @Bean
    TrainingQueueService trainingQueueService() {
        return new TrainingQueueService(SkillCatalog.p0());
    }
}
