package com.starsea.universe;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * P0 已知宇宙种子：44 星系与公共星门环，外加一条隐藏裂隙供发现过滤验收。
 *
 * <p>名称键进入 i18n；坐标仅供客户端星图布局，不参与权威结算。</p>
 */
public final class UniverseSeed {
    private UniverseSeed() {
    }

    public static UniverseCatalog catalog() {
        List<SystemDefinition> systems = new ArrayList<>();
        addBand(systems, "core", "CORE_HIGH", 8, 0.8, 1.0, false);
        addBand(systems, "border", "BORDER_HIGH", 8, 0.5, 0.7, false);
        addBand(systems, "low", "LOW", 10, 0.1, 0.4, false);
        addBand(systems, "null", "NULL", 14, 0.0, 0.0, true);
        addBand(systems, "far", "FAR", 4, 0.0, 0.0, true);

        tagSystems(systems);
        List<TransitLinkDefinition> links = buildPublicRing(systems);
        links.add(new TransitLinkDefinition(
                "link-rift-core-low-01",
                "sys-core-01",
                "sys-low-01",
                "RIFT",
                LinkVisibility.HIDDEN,
                "CRUISER",
                12_000_000L,
                8_000_000L,
                0.72
        ));
        return new UniverseCatalog(List.copyOf(systems), List.copyOf(links));
    }

    private static void addBand(
            List<SystemDefinition> systems,
            String prefix,
            String regionTier,
            int count,
            double securityMin,
            double securityMax,
            boolean sovereigntyEligible
    ) {
        for (int index = 1; index <= count; index++) {
            double t = count == 1 ? 0.0 : (index - 1) / (double) (count - 1);
            double security = securityMin + (securityMax - securityMin) * t;
            double angle = (systems.size() / 44.0) * Math.PI * 2.0;
            double radius = switch (regionTier) {
                case "CORE_HIGH" -> 18.0;
                case "BORDER_HIGH" -> 32.0;
                case "LOW" -> 48.0;
                case "NULL" -> 66.0;
                default -> 84.0;
            };
            String systemId = "sys-%s-%02d".formatted(prefix, index);
            systems.add(new SystemDefinition(
                    systemId,
                    "universe.system.%s%02d".formatted(prefix, index),
                    roundSecurity(security),
                    regionTier,
                    Math.cos(angle) * radius,
                    Math.sin(angle) * radius,
                    (index % 5) - 2.0,
                    marketTypeFor(regionTier),
                    !"FAR".equals(regionTier),
                    sovereigntyEligible,
                    Set.of()
            ));
        }
    }

    private static void tagSystems(List<SystemDefinition> systems) {
        replaceTags(systems, List.of(0, 2, 8, 10, 16, 20), "TRADE_HUB");
        replaceTags(systems, List.of(12, 13, 14, 18, 22, 24, 28, 30), "RICH_ORE");
        replaceTags(systems, List.of(19, 25, 29, 33, 36, 40), "HIGH_EXPLORATION");
        replaceTags(systems, List.of(4, 6, 11, 15, 17, 21, 26, 31, 35, 39), "RIFT_WEIGHT");
    }

    private static void replaceTags(List<SystemDefinition> systems, List<Integer> indexes, String tag) {
        for (Integer index : indexes) {
            SystemDefinition current = systems.get(index);
            Set<String> tags = new LinkedHashSet<>(current.tags());
            tags.add(tag);
            systems.set(index, new SystemDefinition(
                    current.systemId(),
                    current.nameKey(),
                    current.security(),
                    current.regionTier(),
                    current.x(),
                    current.y(),
                    current.z(),
                    current.marketType(),
                    current.buildingPermit(),
                    current.sovereigntyEligible(),
                    Set.copyOf(tags)
            ));
        }
    }

    private static List<TransitLinkDefinition> buildPublicRing(List<SystemDefinition> systems) {
        List<TransitLinkDefinition> links = new ArrayList<>();
        for (int index = 0; index < systems.size(); index++) {
            SystemDefinition from = systems.get(index);
            SystemDefinition to = systems.get((index + 1) % systems.size());
            links.add(gate(from.systemId(), to.systemId(), index + 1));
        }
        // 额外跨环公共门，保证核心到边境有更短邻域。
        links.add(gate("sys-core-01", "sys-border-01", 1001));
        links.add(gate("sys-border-01", "sys-low-01", 1002));
        links.add(gate("sys-low-01", "sys-null-01", 1003));
        links.add(gate("sys-null-01", "sys-far-01", 1004));
        links.add(gate("sys-core-04", "sys-border-04", 1005));
        links.add(gate("sys-border-04", "sys-low-05", 1006));
        return links;
    }

    private static TransitLinkDefinition gate(String from, String to, int sequence) {
        return new TransitLinkDefinition(
                "link-gate-%04d".formatted(sequence),
                from,
                to,
                "GATE",
                LinkVisibility.PUBLIC,
                "BATTLESHIP",
                50_000_000L,
                50_000_000L,
                1.0
        );
    }

    private static String marketTypeFor(String regionTier) {
        return switch (regionTier) {
            case "CORE_HIGH", "BORDER_HIGH" -> "REGIONAL";
            case "LOW" -> "OUTPOST";
            default -> "NONE";
        };
    }

    private static double roundSecurity(double security) {
        return Math.round(security * 10.0) / 10.0;
    }
}
