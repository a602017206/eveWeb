package com.starsea.shared.command;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * 命令接收器的装配配置。
 *
 * <p>db profile 使用 MyBatis-Plus/MySQL 账本；无数据库的测试与原型才允许使用内存适配器。</p>
 */
@Configuration
class CommandConfiguration {

    @Bean
    @Profile("!db")
    CommandStore inMemoryCommandStore() {
        // 测试/原型使用的非权威实现，生产 db profile 不会装配此 Bean。
        return new InMemoryCommandStore();
    }

    @Bean
    CommandReceiptService commandReceiptService(CommandStore commandStore) {
        return new CommandReceiptService(commandStore);
    }
}
