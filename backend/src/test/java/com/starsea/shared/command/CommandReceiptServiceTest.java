package com.starsea.shared.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    private CommandEnvelope command(String payload) {
        return command(UUID.randomUUID(), payload);
    }

    private CommandEnvelope command(UUID commandId, String payload) {
        return new CommandEnvelope("pilot-001", commandId, 0, "rules-1", "navigate", payload);
    }
}
