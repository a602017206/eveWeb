package com.starsea.shared.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.starsea.shared.config.ConfigVersion;
import com.starsea.shared.config.ConfigVersionService;
import com.starsea.shared.config.InMemoryConfigVersionRepository;
import com.starsea.shared.config.UnknownConfigVersionException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CommandReceiptServiceTest {

    @Test
    void returnsTheOriginalReceiptWhenTheSameCommandIsReplayed() {
        var store = new InMemoryCommandStore();
        var service = new CommandReceiptService(store);
        var command = command("{\"destination\":\"sys-aurora\"}");

        var firstReceipt = service.receive(command);
        var replayReceipt = service.receive(command);

        assertEquals(firstReceipt, replayReceipt);
        assertEquals(1, store.outboxEvents().size());
    }

    @Test
    void rejectsACommandIdReusedWithDifferentPayload() {
        var store = new InMemoryCommandStore();
        var service = new CommandReceiptService(store);
        var commandId = UUID.randomUUID();

        service.receive(command(commandId, "{\"destination\":\"sys-aurora\"}"));

        assertThrows(CommandIdConflictException.class,
                () -> service.receive(command(commandId, "{\"destination\":\"sys-borealis\"}")));
    }

    @Test
    void rejectsACommandWithAStaleExpectedVersion() {
        var store = new InMemoryCommandStore();
        var service = new CommandReceiptService(store);

        service.receive(command("{\"destination\":\"sys-aurora\"}"));

        assertThrows(OptimisticVersionException.class,
                () -> service.receive(command(UUID.randomUUID(), "{\"destination\":\"sys-borealis\"}")));
    }

    @Test
    void rejectsACommandThatReferencesAnInactiveRuleVersionBeforeWritingAnyReceipt() {
        var store = new InMemoryCommandStore();
        var versionService = new ConfigVersionService(new InMemoryConfigVersionRepository(Map.of(
                "rules-1", new ConfigVersion("rules-1", "ruleset-v1", true, Instant.EPOCH))));
        var service = new CommandReceiptService(store, new LocalCommandLock(), null, versionService);
        var command = new CommandEnvelope("pilot-001", UUID.randomUUID(), 0,
                "rules-retired", "navigate", "{\"destination\":\"sys-aurora\"}");

        assertThrows(UnknownConfigVersionException.class, () -> service.receive(command));
        assertEquals(0, store.outboxEvents().size());
    }

    private CommandEnvelope command(String payload) {
        return command(UUID.randomUUID(), payload);
    }

    private CommandEnvelope command(UUID commandId, String payload) {
        return new CommandEnvelope("pilot-001", commandId, 0, "rules-1", "navigate", payload);
    }
}
