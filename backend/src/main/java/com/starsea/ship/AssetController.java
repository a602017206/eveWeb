package com.starsea.ship;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import com.starsea.inventory.InventoryStack;
import com.starsea.inventory.ItemPhysicalCatalog;
import java.util.HashMap;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assets")
class AssetController {
    private final ShipFittingService shipFittingService;
    private final InMemoryInventoryLedger inventoryLedger;
    private final ShipAssetCatalog catalog;
    private final StarterKitService starterKit;

    AssetController(
            ShipFittingService shipFittingService,
            InMemoryInventoryLedger inventoryLedger,
            ShipAssetCatalog catalog,
            StarterKitService starterKit
    ) {
        this.shipFittingService = shipFittingService;
        this.inventoryLedger = inventoryLedger;
        this.catalog = catalog;
        this.starterKit = starterKit;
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

    @GetMapping("/hold-capacity")
    Map<String, Object> holdCapacity(
            @RequestParam String ownerId,
            @RequestParam String holdContainer,
            @RequestParam String hullId
    ) {
        HullDefinition hull = catalog.requireHull(hullId);
        double usedVolume = 0;
        double usedMass = 0;
        for (InventoryStack stack : inventoryLedger.list(ownerId)) {
            if (!stack.containerId().equals(holdContainer)) {
                continue;
            }
            usedVolume += ItemPhysicalCatalog.volumeM3(stack.itemId()) * stack.quantity();
            usedMass += ItemPhysicalCatalog.massTons(stack.itemId()) * stack.quantity();
        }
        double massLimit = hull.cargoCapacity() * 2.0;
        Map<String, Object> body = new HashMap<>();
        body.put("hullId", hullId);
        body.put("volumeUsed", usedVolume);
        body.put("volumeLimit", (double) hull.cargoCapacity());
        body.put("massUsed", usedMass);
        body.put("massLimit", massLimit);
        return body;
    }

    @GetMapping("/starter-kit/{ownerId}")
    Map<String, Object> starterStatus(@PathVariable String ownerId) {
        return Map.of("ownerId", ownerId, "claimed", starterKit.hasClaimed(ownerId));
    }

    @PostMapping("/starter-kit/claim")
    StarterKitService.ClaimResult claimStarter(@RequestBody StarterClaimRequest request) {
        String hangar = request.hangarContainer() == null || request.hangarContainer().isBlank()
                ? "HANGAR@station-core-01"
                : request.hangarContainer();
        String hullId = request.hullId() == null || request.hullId().isBlank()
                ? "hull-frigate-yaohuan-01"
                : request.hullId();
        return starterKit.claim(request.ownerId(), hangar, hullId);
    }

    @PostMapping("/inventory/deposit")
    Map<String, Object> deposit(@RequestBody DepositRequest request) {
        if (request.containerId() != null && request.containerId().startsWith("HOLD@")) {
            String hullId = request.hullId() == null ? "hull-frigate-yaohuan-01" : request.hullId();
            StarterKitService.assertHoldCapacity(
                    inventoryLedger,
                    catalog,
                    request.ownerId(),
                    request.containerId(),
                    hullId,
                    request.itemId(),
                    request.quantity()
            );
        }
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
        if (request.toContainer() != null && request.toContainer().startsWith("HOLD@")) {
            String hullId = request.hullId() == null ? "hull-frigate-yaohuan-01" : request.hullId();
            StarterKitService.assertHoldCapacity(
                    inventoryLedger,
                    catalog,
                    request.ownerId(),
                    request.toContainer(),
                    hullId,
                    request.itemId(),
                    request.quantity()
            );
        }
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
            String blueprintOrConfigId,
            String hullId
    ) {
    }

    record TransferRequest(
            String ownerId,
            String fromContainer,
            String toContainer,
            String itemId,
            long quantity,
            String hullId
    ) {
    }

    record StarterClaimRequest(String ownerId, String hangarContainer, String hullId) {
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
