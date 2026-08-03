package com.starsea.shared.command;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CommandConfiguration {
    @Bean
    CommandReceiptService commandReceiptService() {
        return new CommandReceiptService(new InMemoryCommandStore());
    }
}
