package com.starsea.exploration.wormhole;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record PirateBossDefinition(
        String bossId,
        String blueprintItemId,
        String partItemId,
        String outputHullId,
        Set<String> requiredSkillKeys,
        List<PirateBuildInput> buildInputs
) {
}
