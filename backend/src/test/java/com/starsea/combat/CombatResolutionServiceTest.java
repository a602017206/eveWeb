package com.starsea.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.ship.DefenseProfile;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CombatResolutionServiceTest {

    private CombatResolutionService service;

    @BeforeEach
    void setUp() {
        service = new CombatResolutionService();
    }

    @Test
    void damageAppliesStrictlyShieldThenArmorThenStructure() {
        Combatant attacker = combatant("atk", 100, 1000);
        Combatant defender = combatant("def", 100, 1000);
        defender = withLayers(defender, 50, 40, 30);

        CombatResult result = service.resolve(new CombatCommand(
                UUID.randomUUID().toString(),
                42L,
                attacker,
                defender,
                CombatRange.MEDIUM,
                CombatIntent.SUPPRESS,
                List.of(activeWeapon("beam", DamageType.THERMAL, 100, 20)),
                List.of()
        ));

        CombatantSnapshot after = result.defender();
        assertEquals(0, after.shieldHp());
        assertEquals(10, after.armorHp());
        assertEquals(30, after.structureHp());
        assertTrue(result.log().stream().anyMatch(line -> line.contains("SHIELD") && line.contains("ARMOR")));
    }

    @Test
    void weaponDoesNotFireWithoutCapacitor() {
        Combatant attacker = combatant("atk", 5, 1000);
        Combatant defender = withLayers(combatant("def", 100, 1000), 100, 100, 100);

        CombatResult result = service.resolve(new CombatCommand(
                UUID.randomUUID().toString(),
                7L,
                attacker,
                defender,
                CombatRange.CLOSE,
                CombatIntent.SUPPRESS,
                List.of(activeWeapon("beam", DamageType.EM, 50, 20)),
                List.of()
        ));

        assertEquals(100, result.defender().shieldHp());
        assertTrue(result.log().stream().anyMatch(line -> line.contains("NO_CAPACITOR")));
        assertFalse(result.modulesActivated().contains("beam"));
    }

    @Test
    void tackleClearsEvacuateProgress() {
        Combatant attacker = combatant("atk", 200, 1000);
        Combatant defender = withEvacuate(withLayers(combatant("def", 200, 1000), 200, 200, 200), 60);

        CombatResult result = service.resolve(new CombatCommand(
                UUID.randomUUID().toString(),
                9L,
                attacker,
                defender,
                CombatRange.CLOSE,
                CombatIntent.SUPPRESS,
                List.of(new CombatModule("web", ModuleRole.TACKLE, DamageType.KINETIC, 0, 10, true)),
                List.of()
        ));

        assertEquals(0, result.defender().evacuateProgress());
        assertTrue(result.log().stream().anyMatch(line -> line.contains("EVACUATE_RESET")));
    }

    @Test
    void sameCommandIdDoesNotDuplicateLoot() {
        String commandId = UUID.randomUUID().toString();
        Combatant attacker = combatant("atk", 500, 1000);
        Combatant doomed = withLayers(combatant("def", 100, 1000), 10, 10, 10);

        CombatCommand command = new CombatCommand(
                commandId,
                11L,
                attacker,
                doomed,
                CombatRange.CLOSE,
                CombatIntent.SUPPRESS,
                List.of(activeWeapon("rail", DamageType.KINETIC, 200, 15)),
                List.of()
        );

        CombatResult first = service.resolve(command);
        CombatResult second = service.resolve(command);

        assertTrue(first.destroyed());
        assertEquals(first.loot().size(), second.loot().size());
        assertEquals(1, service.lootGrantsFor(commandId));
        assertTrue(first.insurancePayout() > 0);
        assertEquals(first.insurancePayout(), second.insurancePayout());
    }

    private static Combatant combatant(String id, long capacitor, long insuranceBaseline) {
        return new Combatant(
                id,
                "hull-frigate-yaohuan-01",
                capacitor,
                capacitor,
                0,
                0,
                120,
                100,
                80,
                new DefenseProfile(120, 100, 80, 0.2, 0.2, 0.2, 0.2),
                insuranceBaseline,
                List.of("mod-beam-t1", "ore-common")
        );
    }

    private static Combatant withLayers(Combatant base, long shield, long armor, long structure) {
        return new Combatant(
                base.id(),
                base.hullId(),
                base.capacitor(),
                base.capacitorMax(),
                base.heat(),
                base.evacuateProgress(),
                shield,
                armor,
                structure,
                base.defenseProfile(),
                base.insuranceBaseline(),
                base.cargoItemIds()
        );
    }

    private static Combatant withEvacuate(Combatant base, int progress) {
        return new Combatant(
                base.id(),
                base.hullId(),
                base.capacitor(),
                base.capacitorMax(),
                base.heat(),
                progress,
                base.shieldHp(),
                base.armorHp(),
                base.structureHp(),
                base.defenseProfile(),
                base.insuranceBaseline(),
                base.cargoItemIds()
        );
    }

    private static CombatModule activeWeapon(String id, DamageType type, long damage, long capacitorCost) {
        return new CombatModule(id, ModuleRole.WEAPON, type, damage, capacitorCost, true);
    }
}
