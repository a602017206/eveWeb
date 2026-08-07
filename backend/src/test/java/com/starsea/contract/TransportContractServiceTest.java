package com.starsea.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.market.InMemoryWalletLedger;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransportContractServiceTest {

    private InMemoryInventoryLedger inventory;
    private InMemoryWalletLedger wallet;
    private TransportContractService contracts;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        wallet = new InMemoryWalletLedger();
        contracts = new TransportContractService(inventory, wallet);
    }

    @Test
    void rejectsCreateWhenIssuerCannotCoverDeposit() {
        inventory.deposit("issuer", "HANGAR", "mat-alloy-t1", 20, null);
        wallet.deposit("issuer", 50);

        ContractRejectedException ex = assertThrows(
                ContractRejectedException.class,
                () -> contracts.create(
                        "issuer",
                        "station-core-01",
                        "station-border-01",
                        "mat-alloy-t1",
                        20,
                        200,
                        80,
                        100,
                        UUID.randomUUID().toString()
                )
        );
        assertEquals("INSUFFICIENT_DEPOSIT", ex.code());
        assertEquals(20, inventory.quantity("issuer", "HANGAR", "mat-alloy-t1"));
        assertEquals(50, wallet.balance("issuer"));
    }

    @Test
    void breachForfeitsDepositAtomically() {
        inventory.deposit("issuer", "HANGAR", "mat-alloy-t1", 10, null);
        wallet.deposit("issuer", 500);

        TransportContract contract = contracts.create(
                "issuer",
                "station-core-01",
                "station-border-01",
                "mat-alloy-t1",
                10,
                100,
                40,
                50,
                UUID.randomUUID().toString()
        );
        contracts.accept(contract.contractId(), "carrier", UUID.randomUUID().toString());

        TransportContract breached = contracts.breach(contract.contractId(), UUID.randomUUID().toString());
        assertEquals(ContractStatus.BREACHED, breached.status());
        assertEquals(0, inventory.quantity("issuer", "HANGAR", "mat-alloy-t1"));
        assertEquals(0, inventory.quantity("carrier", "HANGAR", "mat-alloy-t1"));
        assertEquals(400, wallet.balance("issuer"));
        assertEquals(100, wallet.balance("carrier"));
    }

    @Test
    void completeDeliversCargoReturnsDepositAndPaysFreight() {
        inventory.deposit("issuer", "HANGAR", "mat-alloy-t1", 10, null);
        wallet.deposit("issuer", 500);

        TransportContract contract = contracts.create(
                "issuer",
                "station-core-01",
                "station-border-01",
                "mat-alloy-t1",
                10,
                100,
                40,
                50,
                UUID.randomUUID().toString()
        );
        contracts.accept(contract.contractId(), "carrier", UUID.randomUUID().toString());
        TransportContract done = contracts.complete(contract.contractId(), UUID.randomUUID().toString());

        assertEquals(ContractStatus.COMPLETED, done.status());
        assertEquals(10, inventory.quantity("issuer", "HANGAR", "mat-alloy-t1"));
        assertEquals(460, wallet.balance("issuer"));
        assertEquals(40, wallet.balance("carrier"));
    }

    @Test
    void sameCommandIdDoesNotDoubleCreate() {
        inventory.deposit("issuer", "HANGAR", "mat-alloy-t1", 20, null);
        wallet.deposit("issuer", 1_000);
        String commandId = UUID.randomUUID().toString();

        contracts.create("issuer", "station-core-01", "station-border-01", "mat-alloy-t1", 10, 100, 40, 50, commandId);
        contracts.create("issuer", "station-core-01", "station-border-01", "mat-alloy-t1", 10, 100, 40, 50, commandId);

        assertEquals(10, inventory.quantity("issuer", "HANGAR", "mat-alloy-t1"));
        assertEquals(900, wallet.balance("issuer"));
        assertEquals(1, contracts.contractCountForCommand(commandId));
    }
}
