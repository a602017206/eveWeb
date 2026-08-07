package com.starsea.contract;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import com.starsea.market.InMemoryWalletLedger;
import com.starsea.market.MarketRejectedException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 运输合同：创建锁定货物与押金；完工退押金付运费；违约押金归承运方。
 */
public class TransportContractService {
    private final InMemoryInventoryLedger inventory;
    private final InMemoryWalletLedger wallet;
    private final Map<String, TransportContract> contracts = new ConcurrentHashMap<>();
    private final Map<String, TransportContract> byCommand = new ConcurrentHashMap<>();
    private final Map<String, Escrow> escrows = new ConcurrentHashMap<>();

    public TransportContractService(InMemoryInventoryLedger inventory, InMemoryWalletLedger wallet) {
        this.inventory = inventory;
        this.wallet = wallet;
    }

    public TransportContract create(
            String issuerId,
            String originStationId,
            String destinationStationId,
            String itemId,
            long quantity,
            long deposit,
            long freight,
            long volume,
            String commandId
    ) {
        TransportContract cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        if (quantity <= 0 || deposit <= 0 || freight < 0 || volume <= 0) {
            throw new ContractRejectedException("INVALID_CONTRACT", "Invalid contract parameters");
        }
        if (inventory.quantity(issuerId, "HANGAR", itemId) < quantity) {
            throw new ContractRejectedException("INSUFFICIENT_ASSETS", "Issuer lacks cargo");
        }
        if (wallet.balance(issuerId) < deposit) {
            throw new ContractRejectedException("INSUFFICIENT_DEPOSIT", "Issuer lacks deposit");
        }
        try {
            inventory.withdraw(issuerId, "HANGAR", itemId, quantity);
            wallet.withdraw(issuerId, deposit);
        } catch (InventoryRejectedException | MarketRejectedException ex) {
            throw new ContractRejectedException("INSUFFICIENT_DEPOSIT", ex.getMessage());
        }

        String contractId = "ctr-" + UUID.randomUUID();
        TransportContract contract = new TransportContract(
                contractId,
                issuerId,
                null,
                originStationId,
                destinationStationId,
                itemId,
                quantity,
                deposit,
                freight,
                volume,
                ContractStatus.OPEN,
                commandId
        );
        contracts.put(contractId, contract);
        escrows.put(contractId, new Escrow(quantity, deposit, freight));
        byCommand.put(commandId, contract);
        return contract;
    }

    public TransportContract accept(String contractId, String carrierId, String commandId) {
        TransportContract cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        TransportContract contract = require(contractId);
        if (contract.status() != ContractStatus.OPEN) {
            throw new ContractRejectedException("BAD_STATUS", "Contract not open");
        }
        if (wallet.balance(contract.issuerId()) < contract.freight()) {
            throw new ContractRejectedException("INSUFFICIENT_FREIGHT", "Issuer cannot pay freight");
        }
        wallet.withdraw(contract.issuerId(), contract.freight());
        TransportContract accepted = contract.withCarrier(carrierId);
        contracts.put(contractId, accepted);
        byCommand.put(commandId, accepted);
        return accepted;
    }

    public TransportContract complete(String contractId, String commandId) {
        TransportContract cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        TransportContract contract = require(contractId);
        if (contract.status() != ContractStatus.IN_TRANSIT) {
            throw new ContractRejectedException("BAD_STATUS", "Contract not in transit");
        }
        Escrow escrow = escrows.remove(contractId);
        inventory.deposit(contract.issuerId(), "HANGAR", contract.itemId(), escrow.cargoQty(), contractId);
        wallet.deposit(contract.issuerId(), escrow.deposit());
        wallet.deposit(contract.carrierId(), escrow.freight());
        TransportContract done = contract.withStatus(ContractStatus.COMPLETED);
        contracts.put(contractId, done);
        byCommand.put(commandId, done);
        return done;
    }

    public TransportContract breach(String contractId, String commandId) {
        TransportContract cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        TransportContract contract = require(contractId);
        if (contract.status() != ContractStatus.IN_TRANSIT) {
            throw new ContractRejectedException("BAD_STATUS", "Contract not in transit");
        }
        Escrow escrow = escrows.remove(contractId);
        // 货物灭失；押金归承运；运费退还发单方
        wallet.deposit(contract.carrierId(), escrow.deposit());
        wallet.deposit(contract.issuerId(), escrow.freight());
        TransportContract breached = contract.withStatus(ContractStatus.BREACHED);
        contracts.put(contractId, breached);
        byCommand.put(commandId, breached);
        return breached;
    }

    public int contractCountForCommand(String commandId) {
        return byCommand.containsKey(commandId) ? 1 : 0;
    }

    public TransportContract require(String contractId) {
        TransportContract contract = contracts.get(contractId);
        if (contract == null) {
            throw new ContractRejectedException("NO_CONTRACT", "Contract not found");
        }
        return contract;
    }

    private record Escrow(long cargoQty, long deposit, long freight) {
    }
}
