package com.starsea.shared.command;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 命令接收器的装配配置。
 *
 * <p>当前使用内存存储让未配置数据库时的 API 可演示；接入 MyBatis-Plus 后必须替换为事务性
 * MySQL 实现，不能把内存状态当作权威资产或结算依据。</p>
 */
@Configuration
class CommandConfiguration {
    @Bean
    CommandReceiptService commandReceiptService() {
        // 临时适配器仅服务于当前无数据库开发阶段。
        return new CommandReceiptService(new InMemoryCommandStore());
    }
}
