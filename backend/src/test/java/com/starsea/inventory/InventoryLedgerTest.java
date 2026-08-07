package com.starsea.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InventoryLedgerTest {

    private InMemoryInventoryLedger ledger;

    @BeforeEach
    void setUp() {
        ledger = new InMemoryInventoryLedger();
    }

    @Test
    void depositAndWithdrawKeepNonNegativeBalance() {
        ledger.deposit("pilot-1", "HOLD", "mod-beam-t1", 3, "bp-mod-beam-t1");
        assertEquals(3, ledger.quantity("pilot-1", "HOLD", "mod-beam-t1"));

        ledger.withdraw("pilot-1", "HOLD", "mod-beam-t1", 2);
        assertEquals(1, ledger.quantity("pilot-1", "HOLD", "mod-beam-t1"));
    }

    @Test
    void withdrawNeverMakesBalanceNegative() {
        ledger.deposit("pilot-1", "HOLD", "mod-beam-t1", 1, "bp-mod-beam-t1");

        InventoryRejectedException error = assertThrows(
                InventoryRejectedException.class,
                () -> ledger.withdraw("pilot-1", "HOLD", "mod-beam-t1", 2)
        );

        assertEquals("INSUFFICIENT", error.code());
        assertEquals(1, ledger.quantity("pilot-1", "HOLD", "mod-beam-t1"));
    }

    @Test
    void transferIsAtomicAcrossContainers() {
        ledger.deposit("pilot-1", "HOLD", "hull-starter-yaohuan", 1, "bp-hull-starter-yaohuan");
        ledger.transfer("pilot-1", "HOLD", "HANGAR", "hull-starter-yaohuan", 1);

        assertEquals(0, ledger.quantity("pilot-1", "HOLD", "hull-starter-yaohuan"));
        assertEquals(1, ledger.quantity("pilot-1", "HANGAR", "hull-starter-yaohuan"));
    }

    @Test
    void failedTransferDoesNotMovePartialQuantity() {
        ledger.deposit("pilot-1", "HOLD", "mod-beam-t1", 1, "bp-mod-beam-t1");

        assertThrows(
                InventoryRejectedException.class,
                () -> ledger.transfer("pilot-1", "HOLD", "HANGAR", "mod-beam-t1", 5)
        );

        assertEquals(1, ledger.quantity("pilot-1", "HOLD", "mod-beam-t1"));
        assertEquals(0, ledger.quantity("pilot-1", "HANGAR", "mod-beam-t1"));
    }
}
