package com.starsea.shared.audit;

import java.time.Instant;
import java.util.UUID;

/**
 * 配置版本审计关联表的一行数据。
 *
 * <p>聚合类型与聚合 ID 采用稳定机器 code，用于从任意账本记录反向定位实际生效的规则版本；
 * 不保存玩家可见名称或客户端显示文本。</p>
 */
public record ConfigVersionReferenceRow(String referenceId, String versionCode, String aggregateType,
                                        String aggregateId, String actorId, String commandId,
                                        String ruleVersion, Instant createdAt) {

    /**
     * 从一次已接受命令构造审计引用。
     *
     * <p>当前统一命令账本以玩家作为聚合边界，因此 aggregateId 与 actorId 都是玩家 ID；
     * 未来舰队、建筑等聚合可复用相同表结构，并使用各自的 aggregateType。</p>
     */
    public static ConfigVersionReferenceRow forPlayerCommand(String playerId, UUID commandId, String ruleVersion,
                                                              Instant createdAt) {
        return new ConfigVersionReferenceRow(UUID.randomUUID().toString(), ruleVersion, "player-command", playerId,
                playerId, commandId.toString(), ruleVersion, createdAt);
    }
}
