package com.starsea.industry;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MiningCycleService {
    private static final long CYCLE_YIELD = 40L;

    private final InMemoryInventoryLedger inventory;
    private final Map<String, ResourceNode> nodes = new ConcurrentHashMap<>();
    private final Map<String, MiningCycleResult> byCommand = new ConcurrentHashMap<>();

    public MiningCycleService(InMemoryInventoryLedger inventory, List<ResourceNode> seedNodes) {
        this.inventory = inventory;
        for (ResourceNode node : seedNodes) {
            nodes.put(node.nodeId(), node);
        }
    }

    public MiningCycleResult cycle(
            String ownerId,
            String nodeId,
            String containerId,
            int cycles,
            String commandId
    ) {
        MiningCycleResult cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        ResourceNode node = nodes.get(nodeId);
        if (node == null) {
            throw new IndustryRejectedException("NO_BELT", "Resource node not found: " + nodeId);
        }
        if (node.remaining() <= 0) {
            throw new IndustryRejectedException("BELT_DEPLETED", "Node depleted: " + nodeId);
        }
        long yield = Math.min(node.remaining(), CYCLE_YIELD * Math.max(1, cycles));
        ResourceNode updated = node.deplete(yield);
        nodes.put(nodeId, updated);
        inventory.deposit(ownerId, containerId, node.oreItemId(), yield, nodeId);
        MiningCycleResult result = new MiningCycleResult(nodeId, node.oreItemId(), yield, commandId);
        byCommand.put(commandId, result);
        return result;
    }

    public void respawn(String nodeId) {
        ResourceNode node = nodes.get(nodeId);
        if (node == null) {
            throw new IndustryRejectedException("NO_BELT", "Resource node not found: " + nodeId);
        }
        nodes.put(nodeId, node.respawn());
    }

    public int cycleCountForCommand(String commandId) {
        return byCommand.containsKey(commandId) ? 1 : 0;
    }

    public ResourceNode node(String nodeId) {
        return nodes.get(nodeId);
    }
}
