package com.starsea.shared.command;

import com.starsea.shared.outbox.OutboxEvent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

public final class CommandReceiptService {
    private final CommandStore commandStore;

    CommandReceiptService(CommandStore commandStore) {
        this.commandStore = commandStore;
    }

    public synchronized CommandReceipt receive(CommandEnvelope command) {
        var fingerprint = fingerprint(command);
        var existing = commandStore.find(command.playerId(), command.commandId());
        if (existing.isPresent()) {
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
        var receipt = new CommandReceipt(command.commandId(), actualVersion + 1, "ACCEPTED", acceptedAt);
        var event = new OutboxEvent(UUID.randomUUID(), command.commandId(), command.playerId(),
                "command.accepted", command.ruleVersion(), command.payload(), acceptedAt);
        commandStore.save(command.playerId(), fingerprint, receipt, event);
        return receipt;
    }

    private String fingerprint(CommandEnvelope command) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            var source = String.join("\n", command.commandType(), command.ruleVersion(), command.payload());
            return HexFormat.of().formatHex(digest.digest(source.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 must be available", exception);
        }
    }
}
