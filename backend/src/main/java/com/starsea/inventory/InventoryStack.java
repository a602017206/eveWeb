package com.starsea.inventory;

/** 库存行：数量与可追溯蓝图/配置 ID。 */
public record InventoryStack(
        String ownerId,
        String containerId,
        String itemId,
        long quantity,
        String blueprintOrConfigId
) {
}
