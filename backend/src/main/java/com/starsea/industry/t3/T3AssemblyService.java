package com.starsea.industry.t3;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.release.ContentReleaseGate;
import com.starsea.release.ContentTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * T3 解析与模块化组装：核心船体 + 2–3 子系统；拆换损耗且需专用工具。
 */
public class T3AssemblyService {
    public static final long FULL_SUBSYSTEM_VALUE = 10;
    public static final long RECOVER_ON_SWAP = 4;

    private final InMemoryInventoryLedger inventory;
    private final ContentReleaseGate gate;
    private final Map<String, T3Recipe> recipes;
    private final Map<String, T3ShipInstance> ships = new ConcurrentHashMap<>();
    private final Map<String, Object> byCommand = new ConcurrentHashMap<>();

    public T3AssemblyService(
            InMemoryInventoryLedger inventory,
            ContentReleaseGate gate,
            Map<String, T3Recipe> recipes
    ) {
        this.inventory = inventory;
        this.gate = gate;
        this.recipes = Map.copyOf(recipes);
    }

    public T3ParseResult parseAncientCore(String ownerId, String coreItemId, String commandId) {
        Object cached = byCommand.get(commandId);
        if (cached instanceof T3ParseResult parseResult) {
            return parseResult;
        }
        gate.assertUnlocked(ContentTier.P2_HEAVY);
        if (!"ancient-core-t3".equals(coreItemId)) {
            throw new T3RejectedException("UNKNOWN_CORE", "Unknown ancient core");
        }
        if (inventory.quantity(ownerId, "HANGAR", coreItemId) < 1) {
            throw new T3RejectedException("NO_CORE", "Missing ancient core");
        }
        inventory.withdraw(ownerId, "HANGAR", coreItemId, 1);
        inventory.deposit(ownerId, "HANGAR", "bp-hull-t3-cruiser-core", 1, null);
        T3ParseResult result = new T3ParseResult("bp-hull-t3-cruiser-core", commandId);
        byCommand.put(commandId, result);
        return result;
    }

    public T3ShipInstance assemble(
            String ownerId,
            String coreBlueprintItemId,
            List<String> subsystemIds,
            String commandId
    ) {
        Object cached = byCommand.get(commandId);
        if (cached instanceof T3ShipInstance ship) {
            return ship;
        }
        gate.assertUnlocked(ContentTier.P2_HEAVY);
        T3Recipe recipe = recipes.get(coreBlueprintItemId);
        if (recipe == null) {
            throw new T3RejectedException("UNKNOWN_RECIPE", "Unknown T3 core blueprint");
        }
        if (subsystemIds == null
                || subsystemIds.size() < recipe.minSubsystems()
                || subsystemIds.size() > recipe.maxSubsystems()) {
            throw new T3RejectedException("SUBSYSTEM_COUNT", "T3 requires 2–3 subsystems");
        }
        for (String subsystemId : subsystemIds) {
            if (!T3Catalog.subsystemIds().contains(subsystemId)) {
                throw new T3RejectedException("UNKNOWN_SUBSYSTEM", "Unknown subsystem " + subsystemId);
            }
            if (inventory.quantity(ownerId, "HANGAR", subsystemId) < 1) {
                throw new T3RejectedException("NO_SUBSYSTEM", "Missing " + subsystemId);
            }
        }
        if (inventory.quantity(ownerId, "HANGAR", coreBlueprintItemId) < 1) {
            throw new T3RejectedException("NO_BLUEPRINT", "Missing core blueprint");
        }
        if (inventory.quantity(ownerId, "HANGAR", recipe.materialItemId()) < recipe.materialQuantity()) {
            throw new T3RejectedException("NO_MATERIALS", "Missing T3 materials");
        }

        inventory.withdraw(ownerId, "HANGAR", coreBlueprintItemId, 1);
        inventory.withdraw(ownerId, "HANGAR", recipe.materialItemId(), recipe.materialQuantity());
        for (String subsystemId : subsystemIds) {
            inventory.withdraw(ownerId, "HANGAR", subsystemId, 1);
        }

        String instanceId = "t3-" + UUID.randomUUID();
        T3ShipInstance ship = new T3ShipInstance(
                instanceId,
                ownerId,
                recipe.outputHullId(),
                List.copyOf(subsystemIds),
                commandId
        );
        ships.put(instanceId, ship);
        inventory.deposit(ownerId, "HANGAR", instanceId, 1, recipe.outputHullId());
        byCommand.put(commandId, ship);
        return ship;
    }

    public T3SwapResult swapSubsystem(
            String ownerId,
            String instanceId,
            String removeSubsystemId,
            String installSubsystemId,
            String commandId
    ) {
        Object cached = byCommand.get(commandId);
        if (cached instanceof T3SwapResult swap) {
            return swap;
        }
        gate.assertUnlocked(ContentTier.P2_HEAVY);
        T3ShipInstance ship = require(instanceId);
        if (!ownerId.equals(ship.ownerId())) {
            throw new T3RejectedException("NOT_OWNER", "Not ship owner");
        }
        if (!ship.subsystemIds().contains(removeSubsystemId)) {
            throw new T3RejectedException("SUBSYSTEM_MISSING", "Subsystem not installed");
        }
        if (inventory.quantity(ownerId, "HANGAR", installSubsystemId) < 1) {
            throw new T3RejectedException("NO_SUBSYSTEM", "Missing replacement subsystem");
        }
        if (inventory.quantity(ownerId, "HANGAR", "tool-t3-refit") < 1) {
            throw new T3RejectedException("NO_TOOL", "Missing T3 refit tool");
        }

        inventory.withdraw(ownerId, "HANGAR", installSubsystemId, 1);
        inventory.withdraw(ownerId, "HANGAR", "tool-t3-refit", 1);
        inventory.deposit(ownerId, "HANGAR", removeSubsystemId + "-scrap", RECOVER_ON_SWAP, null);

        List<String> next = new ArrayList<>(ship.subsystemIds());
        next.remove(removeSubsystemId);
        next.add(installSubsystemId);
        T3ShipInstance updated = new T3ShipInstance(
                ship.instanceId(),
                ship.ownerId(),
                ship.hullId(),
                List.copyOf(next),
                ship.commandId()
        );
        ships.put(instanceId, updated);

        T3SwapResult result = new T3SwapResult(
                instanceId,
                removeSubsystemId,
                installSubsystemId,
                RECOVER_ON_SWAP,
                FULL_SUBSYSTEM_VALUE,
                commandId
        );
        byCommand.put(commandId, result);
        return result;
    }

    public T3ShipInstance require(String instanceId) {
        T3ShipInstance ship = ships.get(instanceId);
        if (ship == null) {
            throw new T3RejectedException("UNKNOWN_SHIP", "Unknown T3 instance");
        }
        return ship;
    }
}
