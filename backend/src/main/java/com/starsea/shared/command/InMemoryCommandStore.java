package com.starsea.shared.command;

import com.starsea.shared.outbox.OutboxEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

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
    public void save(String playerId, String payloadFingerprint, CommandReceipt receipt, OutboxEvent event) {
        commands.put(new CommandKey(playerId, receipt.commandId()), new StoredCommand(payloadFingerprint, receipt));
        versions.put(playerId, receipt.resultingVersion());
        outboxEvents.add(event);
    }

    List<OutboxEvent> outboxEvents() {
        return List.copyOf(outboxEvents);
    }

    private record CommandKey(String playerId, UUID commandId) {
    }
}
