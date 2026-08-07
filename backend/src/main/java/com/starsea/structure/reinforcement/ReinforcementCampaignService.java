package com.starsea.structure.reinforcement;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureClass;
import com.starsea.structure.hull.StructureStatus;
import com.starsea.structure.service.ServiceModuleService;
import com.starsea.structure.service.StructureAclService;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 三阶段强化战：盾/甲各只触发一次；结构归零结算 DESTROYED/TRANSFERRED。
 */
public class ReinforcementCampaignService {
    private final StructureAnchorService anchors;
    private final ServiceModuleService services;
    private final StructureAclService acl;
    private final Map<String, ReinforcementCampaign> byStructure = new ConcurrentHashMap<>();
    private final Map<String, ReinforcementCampaign> byCommand = new ConcurrentHashMap<>();

    public ReinforcementCampaignService(
            StructureAnchorService anchors,
            ServiceModuleService services,
            StructureAclService acl
    ) {
        this.anchors = anchors;
        this.services = services;
        this.acl = acl;
    }

    public ReinforcementCampaign applyDamage(String structureId, String layer, long amount, String commandId) {
        ReinforcementCampaign cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        anchors.require(structureId);
        ReinforcementCampaign campaign = byStructure.computeIfAbsent(structureId, this::newCampaign);
        if (campaign.phase() == ReinforcementPhase.SETTLED) {
            throw new ReinforcementRejectedException("CAMPAIGN_SETTLED", "Campaign already settled");
        }

        ReinforcementCampaign next = switch (layer.toLowerCase()) {
            case "shield" -> applyShield(campaign, amount);
            case "armor" -> applyArmor(campaign, amount);
            case "structure" -> applyStructure(campaign, amount);
            default -> throw new ReinforcementRejectedException("BAD_LAYER", "Unknown layer " + layer);
        };
        byStructure.put(structureId, next);
        byCommand.put(commandId, next);
        return next;
    }

    public ReinforcementCampaign openArmorWindow(String structureId, String commandId) {
        ReinforcementCampaign cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        ReinforcementCampaign campaign = requireCampaign(structureId);
        if (campaign.phase() != ReinforcementPhase.SHIELD) {
            throw new ReinforcementRejectedException("BAD_PHASE", "Armor window requires shield phase");
        }
        ReinforcementCampaign next = new ReinforcementCampaign(
                campaign.campaignId(),
                campaign.structureId(),
                ReinforcementPhase.SHIELD,
                campaign.outcome(),
                campaign.shieldTriggered(),
                false,
                false,
                0,
                maxArmor(anchors.require(structureId).structureClass()),
                campaign.structureHp()
        );
        byStructure.put(structureId, next);
        byCommand.put(commandId, next);
        return next;
    }

    public ReinforcementCampaign openStructureWindow(String structureId, String commandId) {
        ReinforcementCampaign cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        ReinforcementCampaign campaign = requireCampaign(structureId);
        if (campaign.phase() != ReinforcementPhase.ARMOR) {
            throw new ReinforcementRejectedException("BAD_PHASE", "Structure window requires armor phase");
        }
        ReinforcementCampaign next = new ReinforcementCampaign(
                campaign.campaignId(),
                campaign.structureId(),
                ReinforcementPhase.ARMOR,
                campaign.outcome(),
                campaign.shieldTriggered(),
                campaign.armorTriggered(),
                false,
                0,
                0,
                maxStructure(anchors.require(structureId).structureClass())
        );
        byStructure.put(structureId, next);
        byCommand.put(commandId, next);
        return next;
    }

    private ReinforcementCampaign applyShield(ReinforcementCampaign campaign, long amount) {
        if (campaign.shieldTriggered()) {
            throw new ReinforcementRejectedException("PHASE_ALREADY_TRIGGERED", "Shield already reinforced");
        }
        long hp = Math.max(0, campaign.shieldHp() - amount);
        if (hp > 0) {
            ReinforcementCampaign damaged = copy(campaign, campaign.phase(), campaign.outcome(),
                    false, false, false, hp, campaign.armorHp(), campaign.structureHp());
            return damaged;
        }
        services.pauseForReinforcement(campaign.structureId());
        acl.freeze(campaign.structureId());
        return copy(campaign, ReinforcementPhase.SHIELD, CampaignOutcome.NONE,
                true, false, false, 0, campaign.armorHp(), campaign.structureHp());
    }

    private ReinforcementCampaign applyArmor(ReinforcementCampaign campaign, long amount) {
        if (!campaign.shieldTriggered()) {
            throw new ReinforcementRejectedException("BAD_PHASE", "Armor requires shield phase first");
        }
        if (campaign.armorTriggered()) {
            throw new ReinforcementRejectedException("PHASE_ALREADY_TRIGGERED", "Armor already reinforced");
        }
        if (campaign.phase() != ReinforcementPhase.SHIELD && campaign.phase() != ReinforcementPhase.ARMOR) {
            throw new ReinforcementRejectedException("BAD_PHASE", "Armor window not open");
        }
        // 甲窗打开后 armorHp 被重置；若仍为旧满甲且未开窗，允许在 openArmorWindow 后归零
        long hp = Math.max(0, campaign.armorHp() - amount);
        if (hp > 0) {
            return copy(campaign, ReinforcementPhase.SHIELD, CampaignOutcome.NONE,
                    true, false, false, 0, hp, campaign.structureHp());
        }
        return copy(campaign, ReinforcementPhase.ARMOR, CampaignOutcome.NONE,
                true, true, false, 0, 0, campaign.structureHp());
    }

    private ReinforcementCampaign applyStructure(ReinforcementCampaign campaign, long amount) {
        if (!campaign.armorTriggered()) {
            throw new ReinforcementRejectedException("BAD_PHASE", "Structure requires armor phase first");
        }
        if (campaign.structureTriggered()) {
            throw new ReinforcementRejectedException("PHASE_ALREADY_TRIGGERED", "Structure already settled");
        }
        long hp = Math.max(0, campaign.structureHp() - amount);
        if (hp > 0) {
            return copy(campaign, ReinforcementPhase.ARMOR, CampaignOutcome.NONE,
                    true, true, false, 0, 0, hp);
        }
        CampaignOutcome outcome = anchors.require(campaign.structureId()).structureClass()
                == StructureClass.SOVEREIGNTY_CORE
                ? CampaignOutcome.TRANSFERRED
                : CampaignOutcome.DESTROYED;
        StructureStatus status = outcome == CampaignOutcome.TRANSFERRED
                ? StructureStatus.TRANSFERRED
                : StructureStatus.DESTROYED;
        anchors.markStatus(campaign.structureId(), status);
        return copy(campaign, ReinforcementPhase.SETTLED, outcome,
                true, true, true, 0, 0, 0);
    }

    private ReinforcementCampaign newCampaign(String structureId) {
        StructureClass structureClass = anchors.require(structureId).structureClass();
        return new ReinforcementCampaign(
                "cmp-" + UUID.randomUUID(),
                structureId,
                ReinforcementPhase.NONE,
                CampaignOutcome.NONE,
                false,
                false,
                false,
                maxShield(structureClass),
                maxArmor(structureClass),
                maxStructure(structureClass)
        );
    }

    private ReinforcementCampaign requireCampaign(String structureId) {
        ReinforcementCampaign campaign = byStructure.get(structureId);
        if (campaign == null) {
            throw new ReinforcementRejectedException("NO_CAMPAIGN", "No campaign for structure");
        }
        return campaign;
    }

    private static ReinforcementCampaign copy(
            ReinforcementCampaign base,
            ReinforcementPhase phase,
            CampaignOutcome outcome,
            boolean shieldTriggered,
            boolean armorTriggered,
            boolean structureTriggered,
            long shieldHp,
            long armorHp,
            long structureHp
    ) {
        return new ReinforcementCampaign(
                base.campaignId(),
                base.structureId(),
                phase,
                outcome,
                shieldTriggered,
                armorTriggered,
                structureTriggered,
                shieldHp,
                armorHp,
                structureHp
        );
    }

    private static long maxShield(StructureClass structureClass) {
        return switch (structureClass) {
            case MICRO -> 2_000;
            case STANDARD -> 5_000;
            case DEFENSE -> 8_000;
            case SOVEREIGNTY_CORE -> 20_000;
        };
    }

    private static long maxArmor(StructureClass structureClass) {
        return maxShield(structureClass);
    }

    private static long maxStructure(StructureClass structureClass) {
        return maxShield(structureClass);
    }
}
