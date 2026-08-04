package com.starsea.shared.outbox;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Outbox 发布器只在配置了 MySQL 的 db profile 中运行。 */
@Configuration
class OutboxConfiguration {
    @Bean
    @Profile("db")
    OutboxEventDispatcher outboxEventDispatcher(OutboxEventRepository repository, DomainEventBroadcaster broadcaster) {
        return new OutboxEventDispatcher(repository, broadcaster);
    }
}
