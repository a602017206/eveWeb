package com.starsea.exploration.wormhole;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.release.ContentReleaseGate;
import com.starsea.release.ContentTier;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 深层虫洞内容：古代防御节点掉落 T3 核心；洞套洞深层链路需 P2。
 */
public class DeepWormholeContentService {
    private final WormholeRefreshService refresh;
    private final InMemoryInventoryLedger inventory;
    private final ContentReleaseGate gate;
    private final Map<String, DeepSiteLoot> byCommand = new ConcurrentHashMap<>();

    public DeepWormholeContentService(
            WormholeRefreshService refresh,
            InMemoryInventoryLedger inventory,
            ContentReleaseGate gate
    ) {
        this.refresh = refresh;
        this.inventory = inventory;
        this.gate = gate;
    }

    public DeepSiteLoot lootAncientSite(String pilotId, String systemId, String commandId) {
        DeepSiteLoot cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        gate.assertUnlocked(ContentTier.P2_HEAVY);
        if (!systemId.startsWith("wh-deep-")) {
            throw new DeepWormholeRejectedException("NOT_DEEP_LAYER", "Ancient T3 sites exist only in deep wormholes");
        }
        if (!refresh.wormholeSystemIds().contains(systemId)) {
            throw new DeepWormholeRejectedException("UNKNOWN_SYSTEM", "Unknown wormhole system");
        }
        DeepSiteLoot loot = new DeepSiteLoot(systemId, "ancient-core-t3", 1, commandId);
        inventory.deposit(pilotId, "HANGAR", loot.itemId(), loot.quantity(), null);
        byCommand.put(commandId, loot);
        return loot;
    }

    public int ensureDeepNesting(Instant now, long seed) {
        gate.assertUnlocked(ContentTier.P2_HEAVY);
        int created = 0;
        String[] deep = {"wh-deep-01", "wh-deep-02", "wh-deep-03"};
        for (int i = 0; i < deep.length; i++) {
            String from = deep[i];
            String to = deep[(i + 1) % deep.length];
            String id = "wh-e-deep-nest-" + (i + 1);
            refresh.putOrReplaceEntrance(
                    id,
                    from,
                    to,
                    40_000 + (seed % 5_000),
                    12_000,
                    now.plusSeconds(172_800)
            );
            created++;
        }
        // mid → deep feeder
        refresh.putOrReplaceEntrance(
                "wh-e-mid-deep-01",
                "wh-mid-01",
                "wh-deep-01",
                25_000,
                8_000,
                now.plusSeconds(86_400)
        );
        created++;
        return created;
    }
}
