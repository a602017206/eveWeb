package com.starsea.shared.command;

import com.starsea.shared.outbox.OutboxEvent;
import java.util.Optional;

/**
 * 命令领域对持久化的最小端口。
 *
 * <p>MySQL 实现需要把 save 的三个效果放入同一事务，并以玩家与 commandId 的唯一约束防重放。</p>
 */
interface CommandStore {
    Optional<StoredCommand> find(String playerId, java.util.UUID commandId);

    long currentVersion(String playerId);

    /**
     * 原子保存版本推进、幂等回执和待投递事件。
     *
     * @param expectedVersion 本次推进前必须仍然存在的聚合版本
     */
    void save(String playerId, long expectedVersion, String payloadFingerprint, CommandReceipt receipt, OutboxEvent event);
}
