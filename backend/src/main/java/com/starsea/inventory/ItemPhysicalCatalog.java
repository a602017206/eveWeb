package com.starsea.inventory;

/** 物品体积（m³）与打包质量（吨）目录，用于货舱上限。 */
public final class ItemPhysicalCatalog {
    private ItemPhysicalCatalog() {
    }

    public static double volumeM3(String itemId) {
        if (itemId.startsWith("hull-")) {
            return 50.0;
        }
        if (itemId.startsWith("mod-")) {
            return 5.0;
        }
        if (itemId.startsWith("ore-")) {
            return 0.5;
        }
        if (itemId.startsWith("mat-") || itemId.startsWith("comp-") || itemId.startsWith("ammo-")) {
            return 0.1;
        }
        if (itemId.startsWith("gas-") || itemId.startsWith("fuel-")) {
            return 0.2;
        }
        return 1.0;
    }

    public static double massTons(String itemId) {
        if (itemId.startsWith("hull-")) {
            return 25.0;
        }
        if (itemId.startsWith("mod-")) {
            return 2.0;
        }
        if (itemId.startsWith("ore-")) {
            return 0.8;
        }
        return volumeM3(itemId) * 0.5;
    }
}
