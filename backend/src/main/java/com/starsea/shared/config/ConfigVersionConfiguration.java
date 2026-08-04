package com.starsea.shared.config;

import java.time.Instant;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 配置版本校验的启动装配。
 *
 * <p>在配置编辑、审核与发布后台完成前，规则版本以只读种子形式存在。每条写命令仍必须校验该
 * 版本；后续只需将此仓储替换为 MyBatis 读取 {@code config_version} 的实现，不改变命令领域接口。</p>
 */
@Configuration
class ConfigVersionConfiguration {

    @Bean
    ConfigVersionService configVersionService() {
        // rules-1 是首个可结算规则集的稳定 code；事件与账本只引用该 code，而不复制规则数值。
        var initialRules = new ConfigVersion("rules-1", "ruleset-v1", true, Instant.EPOCH);
        return new ConfigVersionService(new InMemoryConfigVersionRepository(Map.of("rules-1", initialRules)));
    }
}
