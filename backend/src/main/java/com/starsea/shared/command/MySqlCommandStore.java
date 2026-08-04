package com.starsea.shared.command;

import com.starsea.shared.audit.ConfigVersionReferenceMapper;
import com.starsea.shared.audit.ConfigVersionReferenceRow;
import com.starsea.shared.outbox.OutboxEvent;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * MySQL 命令账本适配器。
 *
 * <p>调用方的 {@code @Transactional} 边界涵盖版本推进、回执和 Outbox 插入。任一步骤失败时，
 * Spring 会回滚全部 SQL，禁止产生“版本已增加但事件未写入”之类的半完成结算。</p>
 */
@Repository
@Profile("db")
class MySqlCommandStore implements CommandStore {
    private final CommandAggregateVersionMapper versionMapper;
    private final CommandReceiptMapper receiptMapper;
    private final OutboxEventMapper outboxEventMapper;
    private final ConfigVersionReferenceMapper configVersionReferenceMapper;

    MySqlCommandStore(CommandAggregateVersionMapper versionMapper, CommandReceiptMapper receiptMapper,
                      OutboxEventMapper outboxEventMapper, ConfigVersionReferenceMapper configVersionReferenceMapper) {
        this.versionMapper = versionMapper;
        this.receiptMapper = receiptMapper;
        this.outboxEventMapper = outboxEventMapper;
        this.configVersionReferenceMapper = configVersionReferenceMapper;
    }

    @Override
    public Optional<StoredCommand> find(String playerId, UUID commandId) {
        return Optional.ofNullable(receiptMapper.findByPlayerAndCommand(playerId, commandId.toString()))
                .map(row -> new StoredCommand(row.payloadFingerprint(), row.toReceipt()));
    }

    @Override
    public long currentVersion(String playerId) {
        return Optional.ofNullable(versionMapper.findByPlayerId(playerId))
                .map(CommandAggregateVersionRow::version)
                .orElse(0L);
    }

    @Override
    public void save(String playerId, long expectedVersion, String payloadFingerprint, CommandReceipt receipt,
                     OutboxEvent event) {
        advanceVersion(playerId, expectedVersion, receipt.resultingVersion());
        // 复合主键 (player_id, command_id) 是跨进程幂等的最终约束。
        receiptMapper.insert(CommandReceiptRow.from(playerId, payloadFingerprint, expectedVersion, receipt,
                event.ruleVersion()));
        // 审计行与回执、版本推进同事务提交；若规则版本引用写入失败，整条命令必须回滚。
        configVersionReferenceMapper.insert(ConfigVersionReferenceRow.forPlayerCommand(playerId, receipt.commandId(),
                event.ruleVersion(), receipt.acceptedAt()));
        outboxEventMapper.insert(OutboxEventRow.from(event));
    }

    private void advanceVersion(String playerId, long expectedVersion, long resultingVersion) {
        if (expectedVersion == 0) {
            try {
                versionMapper.insert(new CommandAggregateVersionRow(playerId, resultingVersion));
                return;
            } catch (DuplicateKeyException exception) {
                // 两个首条命令并发到达时，只有一个可以插入版本 1。
                throw new OptimisticVersionException(expectedVersion, currentVersion(playerId));
            }
        }

        if (versionMapper.advanceVersion(playerId, expectedVersion, resultingVersion) == 0) {
            throw new OptimisticVersionException(expectedVersion, currentVersion(playerId));
        }
    }
}
