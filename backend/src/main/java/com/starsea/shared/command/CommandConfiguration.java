package com.starsea.shared.command;

import com.starsea.shared.config.ConfigVersionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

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
    @Profile("!db")
    CommandReceiptService localCommandReceiptService(CommandStore commandStore, ConfigVersionService configVersionService) {
        // 本地启动也走同一条规则版本校验链路，防止开发环境形成与生产不同的写命令语义。
        return new CommandReceiptService(commandStore, new LocalCommandLock(), null, configVersionService);
    }

    @Bean
    @Profile("db")
    @ConditionalOnProperty(prefix = "starsea.command.redis-lock", name = "enabled", havingValue = "true", matchIfMissing = true)
    CommandLock redisCommandLock(StringRedisTemplate redisTemplate) {
        return new RedisCommandLock(redisTemplate);
    }

    @Bean
    @Profile("db")
    @ConditionalOnProperty(prefix = "starsea.command.redis-lock", name = "enabled", havingValue = "false")
    CommandLock disabledRedisCommandLock() {
        // 仅供数据库集成测试显式关闭 Redis 时使用，生产环境不得设置为 false。
        return new LocalCommandLock();
    }

    @Bean
    @Profile("db")
    CommandReceiptService databaseCommandReceiptService(CommandStore commandStore, CommandLock commandLock,
                                                         PlatformTransactionManager transactionManager,
                                                         ConfigVersionService configVersionService) {
        return new CommandReceiptService(commandStore, commandLock, new TransactionTemplate(transactionManager),
                configVersionService);
    }
}
