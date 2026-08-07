package com.starsea.market;

import com.starsea.contract.ContractRejectedException;
import com.starsea.contract.TransportContract;
import com.starsea.contract.TransportContractService;
import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/economy")
class EconomyController {
    private final MarketMatchingService market;
    private final TransportContractService contracts;
    private final InMemoryWalletLedger wallet;
    private final InMemoryInventoryLedger inventory;

    EconomyController(
            MarketMatchingService market,
            TransportContractService contracts,
            InMemoryWalletLedger wallet,
            InMemoryInventoryLedger inventory
    ) {
        this.market = market;
        this.contracts = contracts;
        this.wallet = wallet;
        this.inventory = inventory;
    }

    @PostMapping("/wallet/deposit")
    Map<String, Object> deposit(@RequestBody WalletRequest request) {
        wallet.deposit(request.ownerId(), request.amount());
        return Map.of("ownerId", request.ownerId(), "balance", wallet.balance(request.ownerId()));
    }

    @GetMapping("/wallet/{ownerId}")
    Map<String, Object> balance(@PathVariable String ownerId) {
        return Map.of("ownerId", ownerId, "balance", wallet.balance(ownerId));
    }

    @PostMapping("/market/sell")
    MarketOrder sell(@RequestBody OrderRequest request) {
        return market.placeSell(
                request.ownerId(),
                request.stationId(),
                request.itemId(),
                request.quantity(),
                request.price(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/market/buy")
    List<TradeFill> buy(@RequestBody OrderRequest request) {
        return market.placeBuy(
                request.ownerId(),
                request.stationId(),
                request.itemId(),
                request.quantity(),
                request.price(),
                commandId(request.commandId())
        );
    }

    @GetMapping("/market/sells")
    Map<String, Object> openSells(@RequestParam String stationId, @RequestParam String itemId) {
        return Map.of(
                "stationId", stationId,
                "itemId", itemId,
                "quantity", market.openSellQuantity(stationId, itemId),
                "orders", market.openSells(stationId, itemId)
        );
    }

    @PostMapping("/contracts")
    TransportContract createContract(@RequestBody CreateContractRequest request) {
        return contracts.create(
                request.issuerId(),
                request.originStationId(),
                request.destinationStationId(),
                request.itemId(),
                request.quantity(),
                request.deposit(),
                request.freight(),
                request.volume(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/contracts/{contractId}/accept")
    TransportContract accept(@PathVariable String contractId, @RequestBody AcceptRequest request) {
        return contracts.accept(contractId, request.carrierId(), commandId(request.commandId()));
    }

    @PostMapping("/contracts/{contractId}/complete")
    TransportContract complete(@PathVariable String contractId, @RequestBody CommandOnlyRequest request) {
        return contracts.complete(contractId, commandId(request.commandId()));
    }

    @PostMapping("/contracts/{contractId}/breach")
    TransportContract breach(@PathVariable String contractId, @RequestBody CommandOnlyRequest request) {
        return contracts.breach(contractId, commandId(request.commandId()));
    }

    @PostMapping("/demo/trade-route")
    Map<String, Object> demoTradeRoute(@RequestBody(required = false) DemoRequest request) {
        String seller = request == null || request.ownerId() == null ? "local-pilot" : request.ownerId();
        String buyer = seller + "-buyer";
        String carrier = seller + "-carrier";
        String prefix = request == null || request.commandId() == null
                ? UUID.randomUUID().toString()
                : request.commandId();

        inventory.deposit(seller, "HANGAR", "mat-alloy-t1", 10, null);
        wallet.deposit(buyer, 2_000);
        wallet.deposit(seller, 500);

        MarketOrder sell = market.placeSell(
                seller, "station-core-01", "mat-alloy-t1", 5, 80, prefix + "-sell"
        );
        List<TradeFill> fills = market.placeBuy(
                buyer, "station-core-01", "mat-alloy-t1", 5, 100, prefix + "-buy"
        );

        inventory.deposit(seller, "HANGAR", "mat-alloy-t1", 8, null);
        TransportContract contract = contracts.create(
                seller,
                "station-core-01",
                "station-border-01",
                "mat-alloy-t1",
                8,
                100,
                40,
                40,
                prefix + "-contract"
        );
        contracts.accept(contract.contractId(), carrier, prefix + "-accept");
        TransportContract completed = contracts.complete(contract.contractId(), prefix + "-complete");

        return Map.of(
                "sellOrderId", sell.orderId(),
                "fills", fills.size(),
                "contractStatus", completed.status().name(),
                "sellerWallet", wallet.balance(seller),
                "buyerHangarAlloy", inventory.quantity(buyer, "HANGAR", "mat-alloy-t1"),
                "sellerHangarAlloy", inventory.quantity(seller, "HANGAR", "mat-alloy-t1")
        );
    }

    @ExceptionHandler(MarketRejectedException.class)
    ProblemDetail marketRejected(MarketRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    @ExceptionHandler(ContractRejectedException.class)
    ProblemDetail contractRejected(ContractRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    private static String commandId(String provided) {
        return provided == null || provided.isBlank() ? UUID.randomUUID().toString() : provided;
    }

    record WalletRequest(String ownerId, long amount) {
    }

    record OrderRequest(String ownerId, String stationId, String itemId, long quantity, long price, String commandId) {
    }

    record CreateContractRequest(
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
    }

    record AcceptRequest(String carrierId, String commandId) {
    }

    record CommandOnlyRequest(String commandId) {
    }

    record DemoRequest(String ownerId, String commandId) {
    }
}
