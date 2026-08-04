package com.starsea.shared.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 配置版本服务必须拒绝不存在或未激活的规则版本，避免用漂移配置结算。 */
class ConfigVersionServiceTest {

    @Test
    void returnsOnlyActiveConfigurationVersion() {
        var service = new ConfigVersionService(new InMemoryConfigVersionRepository(Map.of(
                "rules-1", new ConfigVersion("rules-1", "ruleset-v1", true, Instant.EPOCH))));

        assertEquals("ruleset-v1", service.requireActive("rules-1").schemaCode());
    }

    @Test
    void rejectsMissingOrInactiveConfigurationVersion() {
        var service = new ConfigVersionService(new InMemoryConfigVersionRepository(Map.of(
                "rules-disabled", new ConfigVersion("rules-disabled", "ruleset-v1", false, Instant.EPOCH))));

        assertThrows(UnknownConfigVersionException.class, () -> service.requireActive("rules-missing"));
        assertThrows(UnknownConfigVersionException.class, () -> service.requireActive("rules-disabled"));
    }
}
