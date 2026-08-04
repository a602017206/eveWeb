package com.starsea.shared.audit;

import java.time.Instant;
import java.util.UUID;

/**
 * 任何可追溯领域写入都应携带的审计最小集。
 *
 * <p>actorId 表示执行者，commandId 关联幂等命令，ruleVersion 指向结算配置；不保存玩家已渲染文本。</p>
 */
public record AuditMetadata(String actorId, UUID commandId, String ruleVersion, Instant createdAt) {
}
