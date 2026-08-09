package com.starsea.industry;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * T2 发明：成功/失败均扣输入；seed 驱动确定性概率（seed/100 &lt; chance → 成功）。
 */
public class InventionJobService {
    private final InMemoryInventoryLedger inventory;
    private final Map<String, InventionRecipe> catalog;
    private final Map<String, InventionResult> byCommand = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> commandCounts = new ConcurrentHashMap<>();

    public InventionJobService(InMemoryInventoryLedger inventory, Map<String, InventionRecipe> catalog) {
        this.inventory = inventory;
        this.catalog = Map.copyOf(catalog);
    }

    public InventionResult invent(String ownerId, String recipeId, long seed, String commandId) {
        InventionResult cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        InventionRecipe recipe = catalog.get(recipeId);
        if (recipe == null) {
            throw new IndustryRejectedException("UNKNOWN_RECIPE", "Unknown invention recipe: " + recipeId);
        }
        for (InventionInput input : recipe.inputs()) {
            if (inventory.quantity(ownerId, "HANGAR", input.itemId()) < input.quantity()) {
                throw new IndustryRejectedException("NO_MATERIALS", "Missing " + input.itemId());
            }
        }
        for (InventionInput input : recipe.inputs()) {
            inventory.withdraw(ownerId, "HANGAR", input.itemId(), input.quantity());
        }

        // 确定性掷骰：roll = seed % 100；成功当 roll 落入成功区间上端（seed=0 必败，seed=99 必成于 chance≤0.99）。
        boolean success = (seed % 100) >= Math.round((1.0 - recipe.successChance()) * 100.0);
        InventionOutcome outcome = success ? InventionOutcome.SUCCESS : InventionOutcome.FAILED;
        int runs = 0;
        if (success) {
            runs = recipe.outputRuns();
            inventory.deposit(ownerId, "HANGAR", recipe.outputBlueprintItemId(), 1, null);
        }

        InventionResult result = new InventionResult(
                "inv-job-" + UUID.randomUUID(),
                recipeId,
                outcome,
                runs,
                commandId
        );
        byCommand.put(commandId, result);
        commandCounts.computeIfAbsent(commandId, ignored -> new AtomicInteger()).incrementAndGet();
        return result;
    }

    public int jobCountForCommand(String commandId) {
        AtomicInteger count = commandCounts.get(commandId);
        return count == null ? 0 : count.get();
    }
}
