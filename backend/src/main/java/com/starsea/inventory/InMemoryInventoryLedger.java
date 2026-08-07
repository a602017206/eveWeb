package com.starsea.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存库存账本。任何扣减路径在余额不足时失败且不写负值。
 */
public final class InMemoryInventoryLedger {
    private final Map<String, InventoryStack> stacks = new ConcurrentHashMap<>();

    private static String key(String ownerId, String containerId, String itemId) {
        return ownerId + "|" + containerId + "|" + itemId;
    }

    public long quantity(String ownerId, String containerId, String itemId) {
        InventoryStack stack = stacks.get(key(ownerId, containerId, itemId));
        return stack == null ? 0L : stack.quantity();
    }

    public synchronized void deposit(String ownerId, String containerId, String itemId, long quantity, String blueprintOrConfigId) {
        requirePositive(quantity);
        String stackKey = key(ownerId, containerId, itemId);
        InventoryStack existing = stacks.get(stackKey);
        if (existing == null) {
            stacks.put(stackKey, new InventoryStack(ownerId, containerId, itemId, quantity, blueprintOrConfigId));
            return;
        }
        stacks.put(stackKey, new InventoryStack(
                ownerId,
                containerId,
                itemId,
                existing.quantity() + quantity,
                existing.blueprintOrConfigId()
        ));
    }

    public synchronized void withdraw(String ownerId, String containerId, String itemId, long quantity) {
        requirePositive(quantity);
        String stackKey = key(ownerId, containerId, itemId);
        InventoryStack existing = stacks.get(stackKey);
        if (existing == null || existing.quantity() < quantity) {
            throw new InventoryRejectedException("INSUFFICIENT", "Insufficient quantity for " + itemId);
        }
        long remaining = existing.quantity() - quantity;
        if (remaining == 0) {
            stacks.remove(stackKey);
        } else {
            stacks.put(stackKey, new InventoryStack(
                    ownerId,
                    containerId,
                    itemId,
                    remaining,
                    existing.blueprintOrConfigId()
            ));
        }
    }

    public synchronized void transfer(
            String ownerId,
            String fromContainer,
            String toContainer,
            String itemId,
            long quantity
    ) {
        requirePositive(quantity);
        String fromKey = key(ownerId, fromContainer, itemId);
        InventoryStack existing = stacks.get(fromKey);
        if (existing == null || existing.quantity() < quantity) {
            throw new InventoryRejectedException("INSUFFICIENT", "Insufficient quantity for transfer of " + itemId);
        }
        String blueprintOrConfigId = existing.blueprintOrConfigId();
        withdraw(ownerId, fromContainer, itemId, quantity);
        deposit(ownerId, toContainer, itemId, quantity, blueprintOrConfigId);
    }

    public List<InventoryStack> list(String ownerId) {
        List<InventoryStack> result = new ArrayList<>();
        for (InventoryStack stack : stacks.values()) {
            if (stack.ownerId().equals(ownerId)) {
                result.add(stack);
            }
        }
        return List.copyOf(result);
    }

    private static void requirePositive(long quantity) {
        if (quantity <= 0) {
            throw new InventoryRejectedException("INVALID_QTY", "Quantity must be positive");
        }
    }
}
