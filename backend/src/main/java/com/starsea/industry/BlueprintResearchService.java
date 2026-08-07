package com.starsea.industry;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class BlueprintResearchService {
    public static final int ME_MAX = 10;
    public static final int TE_MAX = 20;

    private final InMemoryInventoryLedger inventory;
    private final BlueprintCatalog catalog;
    private final Map<String, BlueprintInstance> instances = new ConcurrentHashMap<>();
    private final Map<String, BlueprintInstance> byCommand = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> meResearchCounts = new ConcurrentHashMap<>();

    public BlueprintResearchService(InMemoryInventoryLedger inventory, BlueprintCatalog catalog) {
        this.inventory = inventory;
        this.catalog = catalog;
    }

    public BlueprintInstance registerOriginal(String ownerId, String blueprintTypeId) {
        catalog.require(blueprintTypeId);
        String instanceId = "bpi-" + UUID.randomUUID();
        BlueprintInstance instance = new BlueprintInstance(instanceId, ownerId, blueprintTypeId, 0, 0, null, false);
        instances.put(instanceId, instance);
        inventory.deposit(ownerId, "BLUEPRINT", blueprintTypeId, 1, instanceId);
        return instance;
    }

    public BlueprintInstance researchMe(String ownerId, String instanceId, int levels, String commandId) {
        BlueprintInstance cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        BlueprintInstance current = requireOwned(ownerId, instanceId);
        if (current.copy()) {
            throw new IndustryRejectedException("COPY_LOCKED", "Copies cannot be researched");
        }
        int next = current.materialEfficiency() + levels;
        if (next > ME_MAX) {
            throw new IndustryRejectedException("ME_FLOOR", "ME cannot exceed " + ME_MAX);
        }
        BlueprintInstance updated = replace(current, next, current.timeEfficiency(), current.runsRemaining());
        meResearchCounts.computeIfAbsent(instanceId, ignored -> new AtomicInteger()).incrementAndGet();
        byCommand.put(commandId, updated);
        return updated;
    }

    public BlueprintInstance researchTe(String ownerId, String instanceId, int levels, String commandId) {
        BlueprintInstance cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        BlueprintInstance current = requireOwned(ownerId, instanceId);
        if (current.copy()) {
            throw new IndustryRejectedException("COPY_LOCKED", "Copies cannot be researched");
        }
        int next = current.timeEfficiency() + levels;
        if (next > TE_MAX) {
            throw new IndustryRejectedException("TE_FLOOR", "TE cannot exceed " + TE_MAX);
        }
        BlueprintInstance updated = replace(current, current.materialEfficiency(), next, current.runsRemaining());
        byCommand.put(commandId, updated);
        return updated;
    }

    public BlueprintInstance copy(String ownerId, String instanceId, int runs, String commandId) {
        BlueprintInstance cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        BlueprintInstance original = requireOwned(ownerId, instanceId);
        if (original.copy()) {
            throw new IndustryRejectedException("COPY_LOCKED", "Cannot copy a copy");
        }
        String copyId = "bpi-" + UUID.randomUUID();
        BlueprintInstance copy = new BlueprintInstance(
                copyId,
                ownerId,
                original.blueprintTypeId(),
                original.materialEfficiency(),
                original.timeEfficiency(),
                runs,
                true
        );
        instances.put(copyId, copy);
        inventory.deposit(ownerId, "BLUEPRINT", original.blueprintTypeId() + "-copy", 1, copyId);
        byCommand.put(commandId, copy);
        return copy;
    }

    public void forceMe(String instanceId, int me) {
        BlueprintInstance current = require(instanceId);
        replace(current, me, current.timeEfficiency(), current.runsRemaining());
    }

    public void forceTe(String instanceId, int te) {
        BlueprintInstance current = require(instanceId);
        replace(current, current.materialEfficiency(), te, current.runsRemaining());
    }

    public int meResearchCount(String instanceId) {
        AtomicInteger count = meResearchCounts.get(instanceId);
        return count == null ? 0 : count.get();
    }

    public BlueprintInstance require(String instanceId) {
        BlueprintInstance instance = instances.get(instanceId);
        if (instance == null) {
            throw new IndustryRejectedException("NO_BLUEPRINT", "Blueprint instance not found");
        }
        return instance;
    }

    public BlueprintInstance requireOwned(String ownerId, String instanceId) {
        BlueprintInstance instance = require(instanceId);
        if (!instance.ownerId().equals(ownerId)) {
            throw new IndustryRejectedException("NO_BLUEPRINT", "Blueprint not owned by pilot");
        }
        return instance;
    }

    public void applyRuns(String instanceId, int runsRemaining) {
        BlueprintInstance current = require(instanceId);
        if (!current.copy()) {
            throw new IndustryRejectedException("COPY_LOCKED", "Originals have unlimited runs");
        }
        replace(current, current.materialEfficiency(), current.timeEfficiency(), runsRemaining);
    }

    private BlueprintInstance replace(BlueprintInstance current, int me, int te, Integer runs) {
        BlueprintInstance updated = new BlueprintInstance(
                current.instanceId(),
                current.ownerId(),
                current.blueprintTypeId(),
                me,
                te,
                runs,
                current.copy()
        );
        instances.put(updated.instanceId(), updated);
        return updated;
    }
}
