package com.starsea.shared.command;

import com.starsea.shared.outbox.OutboxEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 无数据库开发阶段的内存适配器。
 *
 * <p>进程重启后会丢失全部数据，绝不能用于生产资产、货币、战斗或市场结算。</p>
 */
final class InMemoryCommandStore implements CommandStore {
    private final Map<CommandKey, StoredCommand> commands = new HashMap<>();
    private final Map<String, Long> versions = new HashMap<>();
    private final List<OutboxEvent> outboxEvents = new ArrayList<>();

    @Override
    public Optional<StoredCommand> find(String playerId, UUID commandId) {
        return Optional.ofNullable(commands.get(new CommandKey(playerId, commandId)));
    }

    @Override
    public long currentVersion(String playerId) {
        return versions.getOrDefault(playerId, 0L);
    }

    @Override
    public void save(String playerId, long expectedVersion, String payloadFingerprint, CommandReceipt receipt,
                     OutboxEvent event) {
        // Service 的同步边界确保这三项内存写入不会被并发调用拆开。
        commands.put(new CommandKey(playerId, receipt.commandId()), new StoredCommand(payloadFingerprint, receipt));
        versions.put(playerId, receipt.resultingVersion());
        outboxEvents.add(event);
    }

    List<OutboxEvent> outboxEvents() {
        // 返回不可变快照，测试和调用方都不能反向修改内部账本。
        return List.copyOf(outboxEvents);
    }

    /** 将幂等键限定在单个玩家域内。 */
    private record CommandKey(String playerId, UUID commandId) {
    }
}
