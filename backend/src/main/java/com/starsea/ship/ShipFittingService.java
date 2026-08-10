package com.starsea.ship;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ShipFittingService {
    private final ShipAssetCatalog catalog;
    private final InMemoryInventoryLedger ledger;
    private final Map<String, FittedShip> ships = new ConcurrentHashMap<>();

    public ShipFittingService(ShipAssetCatalog catalog, InMemoryInventoryLedger ledger) {
        this.catalog = catalog;
        this.ledger = ledger;
    }

    public ShipAssetCatalog catalog() {
        return catalog;
    }

    public FittedShip requireShip(String shipInstanceId) {
        FittedShip ship = ships.get(shipInstanceId);
        if (ship == null) {
            throw new FittingRejectedException("UNKNOWN_SHIP", "Unknown ship instance: " + shipInstanceId);
        }
        return ship;
    }

    public FittedShip ensureShip(String ownerId, String shipInstanceId, String hullId) {
        FittedShip existing = ships.get(shipInstanceId);
        if (existing != null) {
            if (!existing.hullId().equals(hullId) || !existing.ownerId().equals(ownerId)) {
                throw new FittingRejectedException("SHIP_CONFLICT", "Ship instance already bound to another hull/owner");
            }
            return existing;
        }
        if (!hasHull(ownerId, shipInstanceId, hullId)) {
            throw new FittingRejectedException("NO_HULL", "Hull not in hangar/hold: " + hullId);
        }
        catalog.requireHull(hullId);
        FittedShip created = new FittedShip(ownerId, shipInstanceId, hullId, List.of(), 0, 0);
        ships.put(shipInstanceId, created);
        return created;
    }

    private boolean hasHull(String ownerId, String shipInstanceId, String hullId) {
        if (ledger.quantity(ownerId, "HANGAR", hullId) >= 1 || ledger.quantity(ownerId, "HOLD", hullId) >= 1) {
            return true;
        }
        if (ledger.quantity(ownerId, "HOLD@" + shipInstanceId, hullId) >= 1) {
            return true;
        }
        for (var stack : ledger.list(ownerId)) {
            if (stack.itemId().equals(hullId)
                    && stack.quantity() >= 1
                    && (stack.containerId().startsWith("HANGAR@") || stack.containerId().startsWith("HOLD@"))) {
                return true;
            }
        }
        return false;
    }

    private String resolveHoldContainer(String ownerId, String shipInstanceId, String itemId) {
        String scoped = "HOLD@" + shipInstanceId;
        if (ledger.quantity(ownerId, scoped, itemId) >= 1) {
            return scoped;
        }
        if (ledger.quantity(ownerId, "HOLD", itemId) >= 1) {
            return "HOLD";
        }
        return scoped;
    }

    public synchronized FittedShip fit(
            String ownerId,
            String shipInstanceId,
            String hullId,
            String moduleId,
            SlotType slotType,
            int slotIndex,
            Set<String> pilotSkills
    ) {
        FittedShip ship = ensureShip(ownerId, shipInstanceId, hullId);
        HullDefinition hull = catalog.requireHull(hullId);
        ModuleDefinition module = catalog.requireModule(moduleId);

        if (module.slotType() != slotType) {
            throw new FittingRejectedException("SLOT_TYPE", "Module does not match slot type " + slotType);
        }
        if (slotIndex < 0 || slotIndex >= slotCount(hull, slotType)) {
            throw new FittingRejectedException("SLOT_INDEX", "Slot index out of range");
        }
        if (ship.modules().stream().anyMatch(fitted -> fitted.slotType() == slotType && fitted.slotIndex() == slotIndex)) {
            throw new FittingRejectedException("SLOT_OCCUPIED", "Slot already occupied");
        }
        for (String skill : hull.requiredSkills()) {
            if (!pilotSkills.contains(skill)) {
                throw new FittingRejectedException("SKILL", "Missing hull skill " + skill);
            }
        }
        for (String skill : module.requiredSkills()) {
            if (!pilotSkills.contains(skill)) {
                throw new FittingRejectedException("SKILL", "Missing module skill " + skill);
            }
        }
        int nextPower = ship.usedPowerGrid() + module.powerGrid();
        int nextCpu = ship.usedCpu() + module.cpu();
        if (nextPower > hull.powerGrid()) {
            throw new FittingRejectedException("POWER", "Power grid exceeded");
        }
        if (nextCpu > hull.cpu()) {
            throw new FittingRejectedException("CPU", "CPU exceeded");
        }

        try {
            ledger.withdraw(ownerId, resolveHoldContainer(ownerId, shipInstanceId, moduleId), moduleId, 1);
        } catch (InventoryRejectedException exception) {
            throw new FittingRejectedException("INSUFFICIENT_ITEM", exception.getMessage());
        }

        List<FittedModule> modules = new ArrayList<>(ship.modules());
        modules.add(new FittedModule(moduleId, slotType, slotIndex, module.blueprintId()));
        FittedShip updated = new FittedShip(ownerId, shipInstanceId, hullId, List.copyOf(modules), nextPower, nextCpu);
        ships.put(shipInstanceId, updated);
        return updated;
    }

    public synchronized FittedShip unfit(String ownerId, String shipInstanceId, SlotType slotType, int slotIndex) {
        FittedShip ship = requireShip(shipInstanceId);
        if (!ship.ownerId().equals(ownerId)) {
            throw new FittingRejectedException("OWNER", "Ship does not belong to pilot");
        }
        FittedModule target = ship.modules().stream()
                .filter(module -> module.slotType() == slotType && module.slotIndex() == slotIndex)
                .findFirst()
                .orElseThrow(() -> new FittingRejectedException("EMPTY_SLOT", "No module in slot"));
        ModuleDefinition definition = catalog.requireModule(target.moduleId());
        List<FittedModule> modules = ship.modules().stream()
                .filter(module -> !(module.slotType() == slotType && module.slotIndex() == slotIndex))
                .toList();
        FittedShip updated = new FittedShip(
                ownerId,
                shipInstanceId,
                ship.hullId(),
                modules,
                ship.usedPowerGrid() - definition.powerGrid(),
                ship.usedCpu() - definition.cpu()
        );
        ships.put(shipInstanceId, updated);
        ledger.deposit(ownerId, "HOLD@" + shipInstanceId, target.moduleId(), 1, target.blueprintId());
        return updated;
    }

    private static int slotCount(HullDefinition hull, SlotType slotType) {
        return switch (slotType) {
            case HIGH -> hull.highSlots();
            case MID -> hull.midSlots();
            case LOW -> hull.lowSlots();
            case RIG -> hull.rigSlots();
        };
    }
}
