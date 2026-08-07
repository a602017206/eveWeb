package com.starsea.structure.reinforcement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureClass;
import com.starsea.structure.hull.StructureHull;
import com.starsea.structure.hull.StructureSeed;
import com.starsea.structure.hull.StructureStatus;
import com.starsea.structure.hull.StructureServiceType;
import com.starsea.structure.service.ServiceModuleService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReinforcementCampaignTest {

    private StructureAnchorService anchors;
    private ServiceModuleService services;
    private ReinforcementCampaignService campaigns;

    @BeforeEach
    void setUp() {
        anchors = new StructureAnchorService(StructureSeed.catalog());
        services = new ServiceModuleService(anchors);
        campaigns = new ReinforcementCampaignService(
                anchors,
                services,
                new com.starsea.structure.service.StructureAclService(anchors)
        );
    }

    @Test
    void shieldAndArmorEachReinforceOnlyOnce() {
        StructureHull hull = onlineDefense();
        ReinforcementCampaign first = campaigns.applyDamage(
                hull.structureId(), "shield", 10_000, UUID.randomUUID().toString());
        assertEquals(ReinforcementPhase.SHIELD, first.phase());

        ReinforcementRejectedException againShield = assertThrows(
                ReinforcementRejectedException.class,
                () -> campaigns.applyDamage(hull.structureId(), "shield", 10_000, UUID.randomUUID().toString())
        );
        assertEquals("PHASE_ALREADY_TRIGGERED", againShield.code());

        campaigns.openArmorWindow(hull.structureId(), UUID.randomUUID().toString());
        ReinforcementCampaign armor = campaigns.applyDamage(
                hull.structureId(), "armor", 10_000, UUID.randomUUID().toString());
        assertEquals(ReinforcementPhase.ARMOR, armor.phase());

        ReinforcementRejectedException againArmor = assertThrows(
                ReinforcementRejectedException.class,
                () -> campaigns.applyDamage(hull.structureId(), "armor", 10_000, UUID.randomUUID().toString())
        );
        assertEquals("PHASE_ALREADY_TRIGGERED", againArmor.code());
    }

    @Test
    void structureKillSettlesDestroyedAndKeepsHullIdTraceable() {
        StructureHull hull = onlineDefense();
        campaigns.applyDamage(hull.structureId(), "shield", 10_000, UUID.randomUUID().toString());
        campaigns.openArmorWindow(hull.structureId(), UUID.randomUUID().toString());
        campaigns.applyDamage(hull.structureId(), "armor", 10_000, UUID.randomUUID().toString());
        campaigns.openStructureWindow(hull.structureId(), UUID.randomUUID().toString());

        ReinforcementCampaign settled = campaigns.applyDamage(
                hull.structureId(), "structure", 10_000, UUID.randomUUID().toString());
        assertEquals(ReinforcementPhase.SETTLED, settled.phase());
        assertEquals(CampaignOutcome.DESTROYED, settled.outcome());
        assertEquals(StructureStatus.DESTROYED, anchors.require(hull.structureId()).status());
        assertTrue(settled.campaignId().startsWith("cmp-"));
    }

    @Test
    void reinforcementOnePausesNonEssentialServices() {
        StructureHull hull = onlineStandard();
        services.install(hull.structureId(), StructureServiceType.WAREHOUSE, UUID.randomUUID().toString());
        services.install(hull.structureId(), StructureServiceType.ASSEMBLY, UUID.randomUUID().toString());
        services.install(hull.structureId(), StructureServiceType.DOCKING, UUID.randomUUID().toString());

        campaigns.applyDamage(hull.structureId(), "shield", 10_000, UUID.randomUUID().toString());

        assertEquals(
                com.starsea.structure.service.ServiceRuntimeStatus.PAUSED_REINFORCEMENT,
                services.listForStructure(hull.structureId()).stream()
                        .filter(s -> s.serviceType() == StructureServiceType.ASSEMBLY)
                        .findFirst()
                        .orElseThrow()
                        .status()
        );
    }

    private StructureHull onlineDefense() {
        StructureHull hull = anchors.packageHull("owner-1", StructureClass.DEFENSE, UUID.randomUUID().toString());
        anchors.beginAnchor(hull.structureId(), "sys-null-01", -0.2, UUID.randomUUID().toString());
        return anchors.finishAnchor(hull.structureId(), UUID.randomUUID().toString());
    }

    private StructureHull onlineStandard() {
        StructureHull hull = anchors.packageHull("owner-1", StructureClass.STANDARD, UUID.randomUUID().toString());
        anchors.beginAnchor(hull.structureId(), "sys-border-01", 0.2, UUID.randomUUID().toString());
        return anchors.finishAnchor(hull.structureId(), UUID.randomUUID().toString());
    }
}
