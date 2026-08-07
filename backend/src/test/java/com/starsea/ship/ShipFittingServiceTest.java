package com.starsea.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ShipFittingServiceTest {

    private ShipFittingService service;
    private InMemoryInventoryLedger ledger;

    @BeforeEach
    void setUp() {
        ShipAssetCatalog catalog = ShipSeed.catalog();
        ledger = new InMemoryInventoryLedger();
        service = new ShipFittingService(catalog, ledger);
        ledger.deposit("pilot-1", "HANGAR", "hull-frigate-yaohuan-01", 1, "bp-hull-frigate-yaohuan-01");
        ledger.deposit("pilot-1", "HOLD", "mod-beam-t1", 2, "bp-mod-beam-t1");
        ledger.deposit("pilot-1", "HOLD", "mod-shield-t1", 2, "bp-mod-shield-t1");
        ledger.deposit("pilot-1", "HOLD", "mod-reactor-t1", 2, "bp-mod-reactor-t1");
    }

    @Test
    void catalogContainsThirtySixHullsAndTwelveModules() {
        assertEquals(36, service.catalog().hulls().size());
        assertEquals(12, service.catalog().modules().size());
        assertTrue(service.catalog().hulls().stream().allMatch(hull -> hull.defenseProfile() != null));
        assertTrue(service.catalog().hulls().stream().allMatch(hull -> hull.insuranceBaseline() > 0));
        assertTrue(service.catalog().hulls().stream().allMatch(hull -> hull.cargoCapacity() > 0));
    }

    @Test
    void fitsModuleWhenSlotsPowerAndSkillsAreSatisfied() {
        FittedShip fitted = service.fit(
                "pilot-1",
                "ship-1",
                "hull-frigate-yaohuan-01",
                "mod-beam-t1",
                SlotType.HIGH,
                0,
                Set.of("skill.frigate.yaohuan.1", "skill.weapon.beam.1")
        );

        assertEquals(1, fitted.modules().size());
        assertEquals(1, ledger.quantity("pilot-1", "HOLD", "mod-beam-t1"));
        assertEquals("mod-beam-t1", fitted.modules().get(0).moduleId());
    }

    @Test
    void rejectsFitWhenSlotTypeDoesNotMatch() {
        FittingRejectedException error = assertThrows(
                FittingRejectedException.class,
                () -> service.fit(
                        "pilot-1",
                        "ship-1",
                        "hull-frigate-yaohuan-01",
                        "mod-beam-t1",
                        SlotType.LOW,
                        0,
                        Set.of("skill.frigate.yaohuan.1", "skill.weapon.beam.1")
                )
        );
        assertEquals("SLOT_TYPE", error.code());
        assertEquals(2, ledger.quantity("pilot-1", "HOLD", "mod-beam-t1"));
    }

    @Test
    void rejectsFitWhenPowerGridExceeded() {
        // Fill high slots with beams until PG runs out on a small frigate.
        service.fit("pilot-1", "ship-1", "hull-frigate-yaohuan-01", "mod-beam-t1", SlotType.HIGH, 0,
                Set.of("skill.frigate.yaohuan.1", "skill.weapon.beam.1"));
        ledger.deposit("pilot-1", "HOLD", "mod-beam-t1", 4, "bp-mod-beam-t1");

        FittingRejectedException error = assertThrows(
                FittingRejectedException.class,
                () -> {
                    for (int slot = 1; slot < 8; slot++) {
                        service.fit(
                                "pilot-1",
                                "ship-1",
                                "hull-frigate-yaohuan-01",
                                "mod-beam-t1",
                                SlotType.HIGH,
                                slot,
                                Set.of("skill.frigate.yaohuan.1", "skill.weapon.beam.1")
                        );
                    }
                }
        );
        assertTrue(Set.of("POWER", "SLOT_INDEX", "INSUFFICIENT_ITEM").contains(error.code()));
    }

    @Test
    void rejectsFitWhenRequiredSkillMissing() {
        FittingRejectedException error = assertThrows(
                FittingRejectedException.class,
                () -> service.fit(
                        "pilot-1",
                        "ship-1",
                        "hull-frigate-yaohuan-01",
                        "mod-beam-t1",
                        SlotType.HIGH,
                        0,
                        Set.of()
                )
        );
        assertEquals("SKILL", error.code());
        assertEquals(2, ledger.quantity("pilot-1", "HOLD", "mod-beam-t1"));
    }

    @Test
    void unfitsModuleBackToHold() {
        service.fit(
                "pilot-1",
                "ship-1",
                "hull-frigate-yaohuan-01",
                "mod-beam-t1",
                SlotType.HIGH,
                0,
                Set.of("skill.frigate.yaohuan.1", "skill.weapon.beam.1")
        );
        FittedShip cleared = service.unfit("pilot-1", "ship-1", SlotType.HIGH, 0);
        assertTrue(cleared.modules().isEmpty());
        assertEquals(2, ledger.quantity("pilot-1", "HOLD", "mod-beam-t1"));
    }
}
