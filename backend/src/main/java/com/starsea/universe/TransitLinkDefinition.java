package com.starsea.universe;

/** 通道定义；隐藏裂隙在未发现前不得进入 sector 响应。 */
public record TransitLinkDefinition(
        String linkId,
        String fromSystemId,
        String toSystemId,
        String linkType,
        LinkVisibility visibility,
        String shipClassCap,
        long singleMassCap,
        long remainingMass,
        double stability
) {
}
