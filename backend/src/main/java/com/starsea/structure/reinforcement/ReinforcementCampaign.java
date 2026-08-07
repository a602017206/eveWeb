package com.starsea.structure.reinforcement;

public record ReinforcementCampaign(
        String campaignId,
        String structureId,
        ReinforcementPhase phase,
        CampaignOutcome outcome,
        boolean shieldTriggered,
        boolean armorTriggered,
        boolean structureTriggered,
        long shieldHp,
        long armorHp,
        long structureHp
) {
}
