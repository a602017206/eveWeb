package com.starsea.shared.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** 验证命令在无法获得短锁时不会进入版本推进或资产账本写入。 */
class CommandReceiptServiceLockTest {

    @Test
    void rejectsCommandBeforeSettlementWhenRedisLockIsBusy() {
        var store = new InMemoryCommandStore();
        CommandLock busyLock = new CommandLock() {
            @Override
            public <T> T withLock(String lockKey, Supplier<T> action) {
                throw new CommandLockedException();
            }
        };
        var service = new CommandReceiptService(store, busyLock);
        var command = new CommandEnvelope("pilot-lock", UUID.randomUUID(), 0, "rules-1", "navigate", "{}");

        assertThrows(CommandLockedException.class, () -> service.receive(command));
        assertEquals(0, store.currentVersion("pilot-lock"));
        assertEquals(0, store.outboxEvents().size());
    }
}
