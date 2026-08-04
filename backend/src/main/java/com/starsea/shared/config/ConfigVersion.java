package com.starsea.shared.config;

import java.time.Instant;

/**
 * 可被服务端引用的版本化数据配置。
 *
 * <p>数据库和事件只保存版本 code；具体定义由受控配置与 schema 校验后装载，避免把玩家文案
 * 或不可追溯的临时数值写入账本。</p>
 */
public record ConfigVersion(String versionCode, String schemaCode, boolean active, Instant createdAt) {
}
