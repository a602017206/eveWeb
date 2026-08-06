package com.starsea.navigation;

import com.starsea.universe.InMemoryUniverseCatalog;
import com.starsea.universe.TransitLinkDefinition;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 通道剩余质量账本。拒绝通行时不得扣减；并发下不得把余额扣成负数。
 */
public final class InMemoryTransitMassLedger {
    private final Map<String, Long> remainingByLinkId = new ConcurrentHashMap<>();
    private final Map<String, Long> capacityByLinkId = new ConcurrentHashMap<>();

    public InMemoryTransitMassLedger(InMemoryUniverseCatalog catalog) {
        for (TransitLinkDefinition link : catalog.listLinks()) {
            remainingByLinkId.put(link.linkId(), link.remainingMass());
            capacityByLinkId.put(link.linkId(), link.remainingMass());
        }
    }

    public long remainingMass(String linkId) {
        Long remaining = remainingByLinkId.get(linkId);
        if (remaining == null) {
            throw new TransitRejectedException("UNKNOWN_LINK", "Unknown link: " + linkId);
        }
        return remaining;
    }

    public long capacity(String linkId) {
        Long capacity = capacityByLinkId.get(linkId);
        if (capacity == null) {
            throw new TransitRejectedException("UNKNOWN_LINK", "Unknown link: " + linkId);
        }
        return capacity;
    }

    public void replaceRemaining(String linkId, long remaining) {
        if (!remainingByLinkId.containsKey(linkId)) {
            throw new TransitRejectedException("UNKNOWN_LINK", "Unknown link: " + linkId);
        }
        remainingByLinkId.put(linkId, remaining);
    }

    /**
     * 尝试扣减质量。余额不足返回 false 且不修改账本。
     */
    public boolean tryConsume(String linkId, long mass) {
        while (true) {
            Long current = remainingByLinkId.get(linkId);
            if (current == null) {
                throw new TransitRejectedException("UNKNOWN_LINK", "Unknown link: " + linkId);
            }
            if (current < mass) {
                return false;
            }
            if (remainingByLinkId.replace(linkId, current, current - mass)) {
                return true;
            }
        }
    }

    public MassBand band(String linkId) {
        long capacity = capacity(linkId);
        if (capacity <= 0) {
            return MassBand.COLLAPSING;
        }
        return MassBand.fromRatio(remainingMass(linkId) / (double) capacity);
    }
}
