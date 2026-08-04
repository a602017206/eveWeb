package com.starsea.shared.command;

import com.starsea.shared.config.ConfigVersionService;
import com.starsea.shared.outbox.OutboxEvent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 统一命令接收器，负责幂等、版本校验和 Outbox 事件创建。
 *
 * <p>数据库配置下由 Spring 事务包裹一次命令的全部账本写入；版本推进由存储适配器执行乐观更新，
 * 不能依赖单 JVM 锁。</p>
 */
public class CommandReceiptService {
    private final CommandStore commandStore;
    private final CommandLock commandLock;
    private final TransactionTemplate transactionTemplate;
    private final ConfigVersionService configVersionService;

    CommandReceiptService(CommandStore commandStore) {
        this(commandStore, new LocalCommandLock(), null, null);
    }

    CommandReceiptService(CommandStore commandStore, CommandLock commandLock) {
        this(commandStore, commandLock, null, null);
    }

    CommandReceiptService(CommandStore commandStore, CommandLock commandLock, TransactionTemplate transactionTemplate) {
        this(commandStore, commandLock, transactionTemplate, null);
    }

    /**
     * 创建命令接收器。
     *
     * <p>{@code configVersionService} 在生产装配时必传，确保新命令只能使用受控且启用的规则版本。
     * 旧的三个参数构造器仅保留给已有的纯领域测试，避免测试基架本身掩盖账本行为。</p>
     */
    CommandReceiptService(CommandStore commandStore, CommandLock commandLock, TransactionTemplate transactionTemplate,
                          ConfigVersionService configVersionService) {
        this.commandStore = commandStore;
        this.commandLock = commandLock;
        this.transactionTemplate = transactionTemplate;
        this.configVersionService = configVersionService;
    }

    public CommandReceipt receive(CommandEnvelope command) {
        // Redis 锁必须覆盖数据库提交，避免在提交前被下一条同玩家命令抢占。
        return commandLock.withLock("starsea:command:" + command.playerId(), () -> {
            if (transactionTemplate == null) {
                return receiveInTransaction(command);
            }
            return transactionTemplate.execute(status -> receiveInTransaction(command));
        });
    }

    private CommandReceipt receiveInTransaction(CommandEnvelope command) {
        if (configVersionService != null) {
            // 先拒绝未知/停用规则版本，避免生成任何回执、版本推进或待投递事件。
            configVersionService.requireActive(command.ruleVersion());
        }
        var fingerprint = fingerprint(command);
        var existing = commandStore.find(command.playerId(), command.commandId());
        if (existing.isPresent()) {
            // 幂等键已存在时，先验证它仍指向完全相同的玩家意图。
            if (!existing.get().payloadFingerprint().equals(fingerprint)) {
                throw new CommandIdConflictException();
            }
            return existing.get().receipt();
        }

        var actualVersion = commandStore.currentVersion(command.playerId());
        if (command.expectedVersion() != actualVersion) {
            throw new OptimisticVersionException(command.expectedVersion(), actualVersion);
        }

        var acceptedAt = Instant.now();
        // 只有通过版本校验的首次命令才能推进聚合版本。
        var receipt = new CommandReceipt(command.commandId(), actualVersion + 1, "ACCEPTED", acceptedAt);
        var event = new OutboxEvent(UUID.randomUUID(), command.commandId(), command.playerId(),
                "command.accepted", command.ruleVersion(), command.payload(), acceptedAt);
        // 正式适配器必须在同一数据库事务中保存回执、版本和 Outbox 事件。
        commandStore.save(command.playerId(), actualVersion, fingerprint, receipt, event);
        return receipt;
    }

    private String fingerprint(CommandEnvelope command) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            // 类型、规则版本和 payload 都影响语义，任一变化都不能视为同一次重放。
            var source = String.join("\n", command.commandType(), command.ruleVersion(), command.payload());
            return HexFormat.of().formatHex(digest.digest(source.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 must be available", exception);
        }
    }
}
