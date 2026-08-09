package com.starsea.exploration.wormhole;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 海盗首领掉落图纸/部件；混合舰制造需双文明技能前置。
 */
public class PirateLootService {
    private final InMemoryInventoryLedger inventory;
    private final Map<String, PirateBossDefinition> bosses;
    private final Map<String, PirateDropResult> dropsByCommand = new ConcurrentHashMap<>();
    private final Map<String, PirateBuildResult> buildsByCommand = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> dropCounts = new ConcurrentHashMap<>();

    public PirateLootService(InMemoryInventoryLedger inventory, Map<String, PirateBossDefinition> bosses) {
        this.inventory = inventory;
        this.bosses = Map.copyOf(bosses);
    }

    public PirateDropResult resolveBossKill(String pilotId, String bossId, long seed, String commandId) {
        PirateDropResult cached = dropsByCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        PirateBossDefinition boss = bosses.get(bossId);
        if (boss == null) {
            throw new PirateRejectedException("UNKNOWN_BOSS", "Unknown boss " + bossId);
        }
        // seed 预留掉落权重；P0 首领固定掉图纸+部件
        inventory.deposit(pilotId, "HANGAR", boss.blueprintItemId(), 1, null);
        inventory.deposit(pilotId, "HANGAR", boss.partItemId(), 1, null);
        PirateDropResult result = new PirateDropResult(
                "drop-" + UUID.randomUUID(),
                bossId,
                boss.blueprintItemId(),
                boss.partItemId(),
                commandId
        );
        dropsByCommand.put(commandId, result);
        dropCounts.computeIfAbsent(commandId, ignored -> new AtomicInteger()).incrementAndGet();
        return result;
    }

    public PirateBuildResult startPirateBuild(
            String ownerId,
            String blueprintItemId,
            Set<String> skillKeys,
            String commandId
    ) {
        PirateBuildResult cached = buildsByCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        PirateBossDefinition boss = bosses.values().stream()
                .filter(definition -> definition.blueprintItemId().equals(blueprintItemId))
                .findFirst()
                .orElseThrow(() -> new PirateRejectedException("UNKNOWN_BLUEPRINT", "Unknown pirate blueprint"));

        if (!skillKeys.containsAll(boss.requiredSkillKeys())) {
            throw new PirateRejectedException("DUAL_CIV_REQUIRED", "Pirate hull requires dual civilization skills");
        }
        for (PirateBuildInput input : boss.buildInputs()) {
            if (inventory.quantity(ownerId, "HANGAR", input.itemId()) < input.quantity()) {
                throw new PirateRejectedException("NO_MATERIALS", "Missing " + input.itemId());
            }
        }
        for (PirateBuildInput input : boss.buildInputs()) {
            inventory.withdraw(ownerId, "HANGAR", input.itemId(), input.quantity());
        }
        inventory.deposit(ownerId, "HANGAR", boss.outputHullId(), 1, null);
        PirateBuildResult result = new PirateBuildResult(
                "pbuild-" + UUID.randomUUID(),
                boss.outputHullId(),
                commandId
        );
        buildsByCommand.put(commandId, result);
        return result;
    }

    public int dropCountForCommand(String commandId) {
        AtomicInteger count = dropCounts.get(commandId);
        return count == null ? 0 : count.get();
    }
}
