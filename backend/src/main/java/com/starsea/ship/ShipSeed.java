package com.starsea.ship;

import com.starsea.navigation.ShipClass;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** P0 资产目录：36 船体与 12 原型模块，均带 defense_profile 与蓝图追溯 ID。 */
public final class ShipSeed {
    private ShipSeed() {
    }

    public static ShipAssetCatalog catalog() {
        return new ShipAssetCatalog(List.copyOf(buildHulls()), List.copyOf(buildModules()));
    }

    private static List<HullDefinition> buildHulls() {
        List<HullDefinition> hulls = new ArrayList<>();
        Civilization[] civs = Civilization.values();
        for (Civilization civ : civs) {
            hulls.add(hull("starter", civ, 1, ShipClass.FRIGATE, "STARTER", 2, 2, 2, 1, 35, 180, 150, 1_200_000, 250_000,
                    defense(civ, 400, 350, 300)));
        }
        for (Civilization civ : civs) {
            for (int index = 1; index <= 4; index++) {
                hulls.add(hull("frigate", civ, index, ShipClass.FRIGATE, "COMBAT", 3, 3, 3, 2, 45, 220, 200, 1_500_000, 400_000,
                        defense(civ, 500, 450, 400)));
            }
        }
        for (Civilization civ : civs) {
            hulls.add(hull("destroyer", civ, 1, ShipClass.DESTROYER, "COMBAT", 5, 3, 3, 2, 70, 280, 350, 2_200_000, 800_000,
                    defense(civ, 700, 650, 550)));
        }
        for (Civilization civ : civs) {
            hulls.add(hull("industrial", civ, 1, ShipClass.FRIGATE, "INDUSTRY", 1, 3, 2, 1, 40, 200, 2_500, 2_000_000, 500_000,
                    defense(civ, 350, 400, 450)));
        }
        for (Civilization civ : civs) {
            hulls.add(hull("barge", civ, 1, ShipClass.CRUISER, "MINING", 2, 3, 3, 2, 90, 320, 4_000, 8_000_000, 1_200_000,
                    defense(civ, 800, 900, 700)));
        }
        for (Civilization civ : civs) {
            hulls.add(hull("explorer", civ, 1, ShipClass.FRIGATE, "SALVAGE", 2, 4, 2, 2, 42, 240, 300, 1_400_000, 450_000,
                    defense(civ, 380, 360, 420)));
        }
        return hulls;
    }

    private static List<ModuleDefinition> buildModules() {
        return List.of(
                module("mod-beam-t1", "ship.module.beamT1", SlotType.HIGH, 20, 30, "bp-mod-beam-t1",
                        Set.of("skill.weapon.beam.1"), moduleDefense(80, 40, 30)),
                module("mod-rail-t1", "ship.module.railT1", SlotType.HIGH, 22, 28, "bp-mod-rail-t1",
                        Set.of("skill.weapon.rail.1"), moduleDefense(70, 50, 35)),
                module("mod-missile-t1", "ship.module.missileT1", SlotType.HIGH, 18, 35, "bp-mod-missile-t1",
                        Set.of("skill.weapon.missile.1"), moduleDefense(60, 45, 50)),
                module("mod-mining-t1", "ship.module.miningT1", SlotType.HIGH, 15, 25, "bp-mod-mining-t1",
                        Set.of("skill.industry.mining.1"), moduleDefense(50, 40, 40)),
                module("mod-shield-t1", "ship.module.shieldT1", SlotType.MID, 10, 40, "bp-mod-shield-t1",
                        Set.of("skill.defense.shield.1"), moduleDefense(120, 30, 20)),
                module("mod-afterburner-t1", "ship.module.afterburnerT1", SlotType.MID, 12, 30, "bp-mod-afterburner-t1",
                        Set.of("skill.nav.afterburner.1"), moduleDefense(40, 35, 30)),
                module("mod-scanner-t1", "ship.module.scannerT1", SlotType.MID, 8, 45, "bp-mod-scanner-t1",
                        Set.of("skill.explore.scanner.1"), moduleDefense(35, 30, 40)),
                module("mod-cargo-t1", "ship.module.cargoT1", SlotType.MID, 6, 20, "bp-mod-cargo-t1",
                        Set.of("skill.industry.cargo.1"), moduleDefense(30, 40, 35)),
                module("mod-armor-t1", "ship.module.armorT1", SlotType.LOW, 5, 25, "bp-mod-armor-t1",
                        Set.of("skill.defense.armor.1"), moduleDefense(20, 100, 40)),
                module("mod-reactor-t1", "ship.module.reactorT1", SlotType.LOW, 0, 20, "bp-mod-reactor-t1",
                        Set.of("skill.engineering.reactor.1"), moduleDefense(25, 30, 60)),
                module("mod-heat-t1", "ship.module.heatT1", SlotType.LOW, 4, 22, "bp-mod-heat-t1",
                        Set.of("skill.engineering.heat.1"), moduleDefense(25, 35, 45)),
                module("mod-damage-control-t1", "ship.module.damageControlT1", SlotType.LOW, 5, 28, "bp-mod-damage-control-t1",
                        Set.of("skill.defense.structure.1"), moduleDefense(30, 40, 90))
        );
    }

    private static HullDefinition hull(
            String family,
            Civilization civ,
            int index,
            ShipClass shipClass,
            String role,
            int high,
            int mid,
            int low,
            int rig,
            int pg,
            int cpu,
            long cargo,
            long mass,
            long insurance,
            DefenseProfile defense
    ) {
        String civKey = civ.name().toLowerCase();
        String hullId = "hull-%s-%s-%02d".formatted(family, civKey, index);
        Set<String> skills = switch (family) {
            case "destroyer" -> Set.of("skill.destroyer.%s.1".formatted(civKey));
            case "barge" -> Set.of("skill.cruiser.%s.1".formatted(civKey));
            default -> Set.of("skill.frigate.%s.1".formatted(civKey));
        };
        return new HullDefinition(
                hullId,
                "ship.hull.%s.%s%02d".formatted(family, civKey, index),
                civ,
                shipClass,
                role,
                high,
                mid,
                low,
                rig,
                pg,
                cpu,
                cargo,
                mass,
                insurance,
                "bp-" + hullId,
                defense,
                skills
        );
    }

    private static ModuleDefinition module(
            String id,
            String nameKey,
            SlotType slot,
            int pg,
            int cpu,
            String blueprintId,
            Set<String> skills,
            DefenseProfile defense
    ) {
        return new ModuleDefinition(id, nameKey, slot, pg, cpu, blueprintId, defense, skills);
    }

    private static DefenseProfile defense(Civilization civ, long shield, long armor, long structure) {
        return switch (civ) {
            case YAOHUAN -> new DefenseProfile(shield + 80, armor, structure, 0.35, 0.25, 0.20, 0.15);
            case TIECHAO -> new DefenseProfile(shield, armor + 100, structure, 0.15, 0.20, 0.35, 0.30);
            case WUGANG -> new DefenseProfile(shield, armor, structure + 80, 0.20, 0.20, 0.25, 0.25);
            case LENGJING -> new DefenseProfile(shield + 40, armor - 20, structure - 20, 0.30, 0.30, 0.15, 0.15);
        };
    }

    private static DefenseProfile moduleDefense(long shield, long armor, long structure) {
        return new DefenseProfile(shield, armor, structure, 0.20, 0.20, 0.20, 0.20);
    }
}
