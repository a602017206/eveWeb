package com.starsea.ship;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import com.starsea.inventory.InventoryStack;
import com.starsea.inventory.ItemPhysicalCatalog;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 新手礼包：每位飞行员仅可领取一次。 */
public class StarterKitService {
    private final InMemoryInventoryLedger ledger;
    private final Set<String> claimed = ConcurrentHashMap.newKeySet();

    public StarterKitService(InMemoryInventoryLedger ledger) {
        this.ledger = ledger;
    }

    public boolean hasClaimed(String ownerId) {
        return claimed.contains(ownerId);
    }

    public synchronized ClaimResult claim(String ownerId, String hangarContainer, String hullId) {
        if (claimed.contains(ownerId)) {
            throw new InventoryRejectedException("ALREADY_CLAIMED", "Starter kit already claimed by " + ownerId);
        }
        ledger.deposit(ownerId, hangarContainer, hullId, 1, "bp-" + hullId);
        ledger.deposit(ownerId, hangarContainer, "mod-beam-t1", 2, "bp-mod-beam-t1");
        claimed.add(ownerId);
        return new ClaimResult(ownerId, hangarContainer, hullId, true);
    }

    public static void assertHoldCapacity(
            InMemoryInventoryLedger ledger,
            ShipAssetCatalog catalog,
            String ownerId,
            String holdContainer,
            String hullId,
            String incomingItemId,
            long incomingQty
    ) {
        HullDefinition hull = catalog.requireHull(hullId);
        double usedVolume = 0;
        double usedMass = 0;
        for (InventoryStack stack : ledger.list(ownerId)) {
            if (!stack.containerId().equals(holdContainer)) {
                continue;
            }
            usedVolume += ItemPhysicalCatalog.volumeM3(stack.itemId()) * stack.quantity();
            usedMass += ItemPhysicalCatalog.massTons(stack.itemId()) * stack.quantity();
        }
        double addVolume = ItemPhysicalCatalog.volumeM3(incomingItemId) * incomingQty;
        double addMass = ItemPhysicalCatalog.massTons(incomingItemId) * incomingQty;
        if (usedVolume + addVolume > hull.cargoCapacity()) {
            throw new InventoryRejectedException(
                    "CARGO_VOLUME",
                    "Hold volume exceeded: need %.1f / %d m³".formatted(usedVolume + addVolume, hull.cargoCapacity())
            );
        }
        double massLimit = hull.cargoCapacity() * 2.0;
        if (usedMass + addMass > massLimit) {
            throw new InventoryRejectedException(
                    "CARGO_MASS",
                    "Hold mass exceeded: need %.1f / %.1f t".formatted(usedMass + addMass, massLimit)
            );
        }
    }

    public record ClaimResult(String ownerId, String hangarContainer, String hullId, boolean claimed) {
    }
}
