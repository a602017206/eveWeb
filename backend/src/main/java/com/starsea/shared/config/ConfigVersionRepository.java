package com.starsea.shared.config;

import java.util.Optional;

/** 配置版本查询端口；MySQL 适配器将在配置管理功能落地时替换内存种子。 */
interface ConfigVersionRepository {
    Optional<ConfigVersion> findByVersionCode(String versionCode);
}
