package com.starsea.universe;

import java.util.Set;

/** 可序列化的星系定义；不含任何渲染对象。 */
public record SystemDefinition(
        String systemId,
        String nameKey,
        double security,
        String regionTier,
        double x,
        double y,
        double z,
        String marketType,
        boolean buildingPermit,
        boolean sovereigntyEligible,
        Set<String> tags
) {
}
