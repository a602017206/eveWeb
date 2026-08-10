package com.starsea.ship;

import com.starsea.navigation.ShipClass;
import com.starsea.release.ContentTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class HeavyHullCatalog {
    private HeavyHullCatalog() {
    }

    public static List<HullDefinition> p2() {
        List<HullDefinition> hulls = new ArrayList<>();
        for (Civilization civ : Civilization.values()) {
            hulls.add(heavy("battlecruiser", civ, ShipClass.BATTLECRUISER, "COMBAT",
                    6, 5, 5, 3, 140, 420, 800, 12_000_000, 2_500_000,
                    defense(civ, 1_600, 1_400, 1_200), ContentTier.P2_HEAVY));
            hulls.add(heavy("battleship", civ, ShipClass.BATTLESHIP, "COMBAT",
                    8, 6, 6, 3, 200, 520, 1_200, 25_000_000, 6_000_000,
                    defense(civ, 2_800, 2_400, 2_200), ContentTier.P2_HEAVY));
            hulls.add(heavy("freighter", civ, ShipClass.BATTLESHIP, "FREIGHTER",
                    2, 4, 4, 2, 120, 380, 80_000, 40_000_000, 4_000_000,
                    defense(civ, 1_200, 1_800, 2_000), ContentTier.P2_HEAVY));
        }
        // P3 占位：资本舰目录存在但默认锁定
        for (Civilization civ : Civilization.values()) {
            hulls.add(heavy("carrier", civ, ShipClass.CAPITAL, "CARRIER",
                    6, 6, 6, 4, 300, 700, 5_000, 120_000_000, 40_000_000,
                    defense(civ, 6_000, 5_000, 5_000), ContentTier.P3_CAPITAL));
        }
        return List.copyOf(hulls);
    }

    public static ContentTier tierOf(String hullId) {
        if (hullId != null && hullId.contains("carrier")) {
            return ContentTier.P3_CAPITAL;
        }
        return ContentTier.P2_HEAVY;
    }

    private static HullDefinition heavy(
            String family,
            Civilization civ,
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
            DefenseProfile defense,
            ContentTier ignoredTier
    ) {
        String civKey = civ.name().toLowerCase();
        String hullId = "hull-%s-%s-01".formatted(family, civKey);
        String skill = switch (family) {
            case "battlecruiser" -> "skill.battlecruiser.%s.1".formatted(civKey);
            case "battleship" -> "skill.battleship.%s.1".formatted(civKey);
            case "freighter" -> "skill.freighter.%s.1".formatted(civKey);
            case "carrier" -> "skill.capital.%s.1".formatted(civKey);
            default -> "skill.frigate.%s.1".formatted(civKey);
        };
        return new HullDefinition(
                hullId,
                "ship.hull.%s.%s01".formatted(family, civKey),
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
                Set.of(skill)
        );
    }

    private static DefenseProfile defense(Civilization civ, long shield, long armor, long structure) {
        return switch (civ) {
            case YAOHUAN -> new DefenseProfile(shield + 120, armor, structure, 0.35, 0.25, 0.20, 0.15);
            case TIECHAO -> new DefenseProfile(shield, armor + 140, structure, 0.15, 0.20, 0.35, 0.30);
            case WUGANG -> new DefenseProfile(shield, armor, structure + 120, 0.20, 0.20, 0.25, 0.25);
            case LENGJING -> new DefenseProfile(shield + 60, armor - 40, structure - 40, 0.30, 0.30, 0.15, 0.15);
        };
    }
}
