package com.starsea.exploration.wormhole;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PirateBlueprintDropTest {

    private InMemoryInventoryLedger inventory;
    private PirateLootService loot;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        loot = new PirateLootService(inventory, PirateCatalog.p0());
    }

    @Test
    void bossDropGrantsPirateBlueprintAndPart() {
        PirateDropResult result = loot.resolveBossKill(
                "pilot-1",
                "npc-pirate-boss-yaohuan-tiechao",
                77L,
                UUID.randomUUID().toString()
        );
        assertEquals("bp-hull-pirate-hybrid-yt-01", result.blueprintItemId());
        assertEquals("part-pirate-hybrid-core", result.partItemId());
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", result.blueprintItemId()));
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", result.partItemId()));
    }

    @Test
    void manufacturingRequiresDualCivilizationSkills() {
        inventory.deposit("pilot-1", "HANGAR", "bp-hull-pirate-hybrid-yt-01", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "part-pirate-hybrid-core", 1, null);
        inventory.deposit("pilot-1", "HANGAR", "mat-electronics-t1", 40, null);

        PirateRejectedException missing = assertThrows(
                PirateRejectedException.class,
                () -> loot.startPirateBuild(
                        "pilot-1",
                        "bp-hull-pirate-hybrid-yt-01",
                        java.util.Set.of("skill.frigate.yaohuan.3"),
                        UUID.randomUUID().toString()
                )
        );
        assertEquals("DUAL_CIV_REQUIRED", missing.code());

        PirateBuildResult built = loot.startPirateBuild(
                "pilot-1",
                "bp-hull-pirate-hybrid-yt-01",
                java.util.Set.of("skill.frigate.yaohuan.3", "skill.frigate.tiechao.3"),
                UUID.randomUUID().toString()
        );
        assertEquals("hull-pirate-hybrid-yt-01", built.outputHullId());
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", "hull-pirate-hybrid-yt-01"));
        assertEquals(0, inventory.quantity("pilot-1", "HANGAR", "part-pirate-hybrid-core"));
    }

    @Test
    void sameCommandIdDoesNotDoubleDrop() {
        String commandId = UUID.randomUUID().toString();
        loot.resolveBossKill("pilot-1", "npc-pirate-boss-yaohuan-tiechao", 10L, commandId);
        loot.resolveBossKill("pilot-1", "npc-pirate-boss-yaohuan-tiechao", 10L, commandId);
        assertEquals(1, inventory.quantity("pilot-1", "HANGAR", "bp-hull-pirate-hybrid-yt-01"));
        assertEquals(1, loot.dropCountForCommand(commandId));
    }

    @Test
    void unknownBossRejected() {
        PirateRejectedException ex = assertThrows(
                PirateRejectedException.class,
                () -> loot.resolveBossKill("pilot-1", "npc-unknown", 1L, UUID.randomUUID().toString())
        );
        assertEquals("UNKNOWN_BOSS", ex.code());
        assertTrue(ex.getMessage().contains("npc-unknown"));
    }
}
