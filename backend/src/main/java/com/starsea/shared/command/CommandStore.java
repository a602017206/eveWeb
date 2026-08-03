package com.starsea.shared.command;

import com.starsea.shared.outbox.OutboxEvent;
import java.util.Optional;

interface CommandStore {
    Optional<StoredCommand> find(String playerId, java.util.UUID commandId);

    long currentVersion(String playerId);

    void save(String playerId, String payloadFingerprint, CommandReceipt receipt, OutboxEvent event);
}
