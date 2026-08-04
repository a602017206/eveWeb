package com.starsea.shared.config;

/** 统一校验规则/数据配置版本，防止客户端引用已废弃数值进行结算。 */
public final class ConfigVersionService {
    private final ConfigVersionRepository repository;

    public ConfigVersionService(ConfigVersionRepository repository) {
        this.repository = repository;
    }

    /** 返回唯一允许用于新命令结算的激活配置版本。 */
    public ConfigVersion requireActive(String versionCode) {
        return repository.findByVersionCode(versionCode)
                .filter(ConfigVersion::active)
                .orElseThrow(() -> new UnknownConfigVersionException(versionCode));
    }
}
