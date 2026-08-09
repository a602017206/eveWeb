package com.starsea.sovereignty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureClass;
import com.starsea.structure.hull.StructureHull;
import com.starsea.structure.hull.StructureSeed;
import com.starsea.structure.hull.StructureStatus;
import com.starsea.structure.reinforcement.CampaignOutcome;
import com.starsea.structure.reinforcement.ReinforcementCampaign;
import com.starsea.structure.reinforcement.ReinforcementCampaignService;
import com.starsea.structure.service.ServiceModuleService;
import com.starsea.structure.service.StructureAclService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StructureTransferTest {

    private StructureAnchorService anchors;
    private ReinforcementCampaignService campaigns;
    private SovereigntyClaimService sovereignty;

    @BeforeEach
    void setUp() {
        anchors = new StructureAnchorService(StructureSeed.catalog());
        ServiceModuleService services = new ServiceModuleService(anchors);
        StructureAclService acl = new StructureAclService(anchors);
        campaigns = new ReinforcementCampaignService(anchors, services, acl);
        sovereignty = new SovereigntyClaimService(SovereigntyCatalog.p0());
    }

    @Test
    void structureFinalBattleTransfersWithoutMintingAssets() {
        StructureHull hull = anchors.packageHull("fleet-def", StructureClass.SOVEREIGNTY_CORE, UUID.randomUUID().toString());
        anchors.beginAnchor(hull.structureId(), "sys-null-01", -0.1, UUID.randomUUID().toString());
        anchors.finishAnchor(hull.structureId(), UUID.randomUUID().toString());

        campaigns.applyDamage(hull.structureId(), "shield", 50_000, UUID.randomUUID().toString());
        campaigns.openArmorWindow(hull.structureId(), UUID.randomUUID().toString());
        campaigns.applyDamage(hull.structureId(), "armor", 50_000, UUID.randomUUID().toString());
        campaigns.openStructureWindow(hull.structureId(), UUID.randomUUID().toString());
        ReinforcementCampaign campaign = campaigns.applyDamage(
                hull.structureId(),
                "structure",
                50_000,
                UUID.randomUUID().toString()
        );

        assertEquals(CampaignOutcome.TRANSFERRED, campaign.outcome());
        assertEquals(StructureStatus.TRANSFERRED, anchors.require(hull.structureId()).status());

        TransferResult transfer = sovereignty.recordTransfer(
                hull.structureId(),
                "sys-null-01",
                "fleet-atk",
                UUID.randomUUID().toString()
        );
        assertEquals(0, transfer.mintedIsk());
        assertEquals(0, transfer.mintedItems());
        assertEquals("fleet-atk", transfer.newOwnerFleetId());
        assertEquals(hull.structureId(), transfer.structureId());
    }
}
