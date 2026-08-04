package com.starsea.shared.config;

import java.util.Map;
import java.util.Optional;

/** 无数据库配置管理 UI 前的只读种子仓储，不能承载运行期配置写入。 */
/**
 * 只读内存配置版本仓储。
 *
 * <p>该实现仅用于尚未提供配置管理后台前的服务端启动种子，以及不依赖数据库的单元测试；
 * 它从不接受运行期写入，因此不能成为玩家或运营接口的目标。</p>
 */
public final class InMemoryConfigVersionRepository implements ConfigVersionRepository {
    private final Map<String, ConfigVersion> versions;

    public InMemoryConfigVersionRepository(Map<String, ConfigVersion> versions) {
        this.versions = Map.copyOf(versions);
    }

    @Override
    public Optional<ConfigVersion> findByVersionCode(String versionCode) {
        return Optional.ofNullable(versions.get(versionCode));
    }
}
