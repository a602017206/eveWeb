package com.starsea.ship;

import com.starsea.release.ContentReleaseGate;
import com.starsea.release.ContentTier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * P2 重型舰封装：战巡/战列/货舰；资本舰仍受 P3 门禁。
 */
public class HeavyHullService {
    private final Map<String, HullDefinition> byId;
    private final ContentReleaseGate gate;
    private final Map<String, ShipInstance> byCommand = new ConcurrentHashMap<>();

    public HeavyHullService(List<HullDefinition> catalog, ContentReleaseGate gate) {
        this.byId = catalog.stream().collect(Collectors.toUnmodifiableMap(HullDefinition::hullId, Function.identity()));
        this.gate = gate;
    }

    public ShipInstance packageHull(String ownerId, String hullId, Set<String> skillKeys, String commandId) {
        ShipInstance cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        HullDefinition definition = byId.get(hullId);
        if (definition == null) {
            throw new HeavyShipRejectedException("UNKNOWN_HULL", "Unknown heavy hull " + hullId);
        }
        ContentTier tier = HeavyHullCatalog.tierOf(hullId);
        gate.assertUnlocked(tier);
        if (!skillKeys.containsAll(definition.requiredSkills())) {
            throw new HeavyShipRejectedException("SKILL_REQUIRED", "Missing heavy hull skills");
        }
        ShipInstance instance = new ShipInstance(
                "ship-" + UUID.randomUUID(),
                ownerId,
                hullId,
                definition.shipClass(),
                definition.mass(),
                tier,
                commandId
        );
        byCommand.put(commandId, instance);
        return instance;
    }

    public List<HullDefinition> listAvailable() {
        return byId.values().stream()
                .filter(hull -> gate.isUnlocked(HeavyHullCatalog.tierOf(hull.hullId())))
                .toList();
    }
}
