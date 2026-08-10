package com.starsea.ship;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import com.starsea.inventory.InventoryStack;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assets")
class AssetController {
    private final ShipFittingService shipFittingService;
    private final InMemoryInventoryLedger inventoryLedger;
    private final ShipAssetCatalog catalog;

    AssetController(
            ShipFittingService shipFittingService,
            InMemoryInventoryLedger inventoryLedger,
            ShipAssetCatalog catalog
    ) {
        this.shipFittingService = shipFittingService;
        this.inventoryLedger = inventoryLedger;
        this.catalog = catalog;
    }

    @GetMapping("/catalog/hulls")
    List<HullDefinition> hulls() {
        return catalog.hulls();
    }

    @GetMapping("/catalog/modules")
    List<ModuleDefinition> modules() {
        return catalog.modules();
    }

    @GetMapping("/inventory/{ownerId}")
    List<InventoryStack> inventory(@PathVariable String ownerId) {
        return inventoryLedger.list(ownerId);
    }

    @PostMapping("/inventory/deposit")
    Map<String, Object> deposit(@RequestBody DepositRequest request) {
        inventoryLedger.deposit(
                request.ownerId(),
                request.containerId(),
                request.itemId(),
                request.quantity(),
                request.blueprintOrConfigId()
        );
        return Map.of(
                "ownerId", request.ownerId(),
                "itemId", request.itemId(),
                "quantity", inventoryLedger.quantity(request.ownerId(), request.containerId(), request.itemId())
        );
    }

    @PostMapping("/inventory/transfer")
    Map<String, Object> transfer(@RequestBody TransferRequest request) {
        inventoryLedger.transfer(
                request.ownerId(),
                request.fromContainer(),
                request.toContainer(),
                request.itemId(),
                request.quantity()
        );
        return Map.of(
                "ownerId", request.ownerId(),
                "itemId", request.itemId(),
                "fromContainer", request.fromContainer(),
                "toContainer", request.toContainer(),
                "quantity", request.quantity()
        );
    }

    @PostMapping("/ships/{shipInstanceId}/fit")
    FittedShip fit(@PathVariable String shipInstanceId, @RequestBody FitRequest request) {
        return shipFittingService.fit(
                request.ownerId(),
                shipInstanceId,
                request.hullId(),
                request.moduleId(),
                request.slotType(),
                request.slotIndex(),
                request.skills() == null ? Set.of() : request.skills()
        );
    }

    @PostMapping("/ships/{shipInstanceId}/unfit")
    FittedShip unfit(@PathVariable String shipInstanceId, @RequestBody UnfitRequest request) {
        return shipFittingService.unfit(request.ownerId(), shipInstanceId, request.slotType(), request.slotIndex());
    }

    @GetMapping("/ships/{shipInstanceId}")
    FittedShip ship(@PathVariable String shipInstanceId) {
        return shipFittingService.requireShip(shipInstanceId);
    }

    @ExceptionHandler(FittingRejectedException.class)
    ProblemDetail fittingRejected(FittingRejectedException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        detail.setType(java.net.URI.create("urn:starsea:fitting-rejected"));
        detail.setProperty("code", exception.code());
        return detail;
    }

    @ExceptionHandler(InventoryRejectedException.class)
    ProblemDetail inventoryRejected(InventoryRejectedException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        detail.setType(java.net.URI.create("urn:starsea:inventory-rejected"));
        detail.setProperty("code", exception.code());
        return detail;
    }

    record DepositRequest(
            String ownerId,
            String containerId,
            String itemId,
            long quantity,
            String blueprintOrConfigId
    ) {
    }

    record TransferRequest(
            String ownerId,
            String fromContainer,
            String toContainer,
            String itemId,
            long quantity
    ) {
    }

    record FitRequest(
            String ownerId,
            String hullId,
            String moduleId,
            SlotType slotType,
            int slotIndex,
            Set<String> skills
    ) {
    }

    record UnfitRequest(String ownerId, SlotType slotType, int slotIndex) {
    }
}
