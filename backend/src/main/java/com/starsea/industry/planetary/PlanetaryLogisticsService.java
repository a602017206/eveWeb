package com.starsea.industry.planetary;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 行星上行：需轨道物流在线；并发不超储量；幂等 commandId。
 */
public class PlanetaryLogisticsService {
    private final InMemoryInventoryLedger inventory;
    private final Map<String, String> outputByExtractor;
    private final Map<String, PlanetaryExtractor> extractors = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> remaining = new ConcurrentHashMap<>();
    private final Map<String, Boolean> orbitalOnline = new ConcurrentHashMap<>();
    private final Map<String, UplinkResult> byCommand = new ConcurrentHashMap<>();

    public PlanetaryLogisticsService(InMemoryInventoryLedger inventory, Map<String, String> outputByExtractor) {
        this.inventory = inventory;
        this.outputByExtractor = Map.copyOf(outputByExtractor);
    }

    public void registerExtractor(String extractorId, String systemId, String planetId, long pool) {
        String output = outputByExtractor.getOrDefault(extractorId, "mat-planetary-industrial");
        extractors.put(extractorId, new PlanetaryExtractor(extractorId, systemId, planetId, output, pool));
        remaining.put(extractorId, new AtomicLong(pool));
    }

    public void setOrbitalLinkOnline(String extractorId, boolean online) {
        requireExtractor(extractorId);
        orbitalOnline.put(extractorId, online);
    }

    public long remaining(String extractorId) {
        AtomicLong value = remaining.get(extractorId);
        if (value == null) {
            throw new PlanetaryRejectedException("UNKNOWN_EXTRACTOR", "Unknown extractor");
        }
        return value.get();
    }

    public UplinkResult uplink(String ownerId, String extractorId, long quantity, String commandId) {
        UplinkResult cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        PlanetaryExtractor extractor = requireExtractor(extractorId);
        if (!Boolean.TRUE.equals(orbitalOnline.get(extractorId))) {
            throw new PlanetaryRejectedException("NO_ORBITAL_LINK", "Orbital logistics offline");
        }
        AtomicLong pool = remaining.get(extractorId);
        while (true) {
            long current = pool.get();
            if (current < quantity) {
                throw new PlanetaryRejectedException("DEPLETED", "Planetary pool exhausted");
            }
            if (pool.compareAndSet(current, current - quantity)) {
                inventory.deposit(ownerId, "HANGAR", extractor.outputItemId(), quantity, null);
                UplinkResult result = new UplinkResult(
                        extractorId,
                        ownerId,
                        extractor.outputItemId(),
                        quantity,
                        current - quantity,
                        commandId
                );
                byCommand.put(commandId, result);
                return result;
            }
        }
    }

    private PlanetaryExtractor requireExtractor(String extractorId) {
        PlanetaryExtractor extractor = extractors.get(extractorId);
        if (extractor == null) {
            throw new PlanetaryRejectedException("UNKNOWN_EXTRACTOR", "Unknown extractor " + extractorId);
        }
        return extractor;
    }
}
