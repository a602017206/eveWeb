package com.starsea.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureClass;
import com.starsea.structure.hull.StructureHull;
import com.starsea.structure.hull.StructureSeed;
import com.starsea.structure.hull.StructureStatus;
import com.starsea.structure.reinforcement.CampaignOutcome;
import com.starsea.structure.reinforcement.ReinforcementCampaign;
import com.starsea.structure.reinforcement.ReinforcementCampaignService;
import com.starsea.structure.reinforcement.ReinforcementPhase;
import com.starsea.structure.service.ServiceModuleService;
import com.starsea.structure.service.StructureAclService;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 端到端：建筑盾→甲→结构强化战结算。 */
class StructureReinforcementLoopTest {

    @Test
    void shieldArmorStructureCampaignSettlesDestroyed() {
        StructureAnchorService anchors = new StructureAnchorService(StructureSeed.catalog());
        ServiceModuleService services = new ServiceModuleService(anchors);
        StructureAclService acl = new StructureAclService(anchors);
        ReinforcementCampaignService campaigns = new ReinforcementCampaignService(anchors, services, acl);

        StructureHull hull = anchors.packageHull("owner-1", StructureClass.DEFENSE, UUID.randomUUID().toString());
        anchors.beginAnchor(hull.structureId(), "sys-null-01", -0.2, UUID.randomUUID().toString());
        anchors.finishAnchor(hull.structureId(), UUID.randomUUID().toString());

        campaigns.applyDamage(hull.structureId(), "shield", 20_000, UUID.randomUUID().toString());
        campaigns.openArmorWindow(hull.structureId(), UUID.randomUUID().toString());
        campaigns.applyDamage(hull.structureId(), "armor", 20_000, UUID.randomUUID().toString());
        campaigns.openStructureWindow(hull.structureId(), UUID.randomUUID().toString());
        ReinforcementCampaign settled = campaigns.applyDamage(
                hull.structureId(), "structure", 20_000, UUID.randomUUID().toString()
        );

        assertEquals(ReinforcementPhase.SETTLED, settled.phase());
        assertEquals(CampaignOutcome.DESTROYED, settled.outcome());
        assertEquals(StructureStatus.DESTROYED, anchors.require(hull.structureId()).status());
    }
}
