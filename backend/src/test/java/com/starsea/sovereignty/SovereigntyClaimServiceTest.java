package com.starsea.sovereignty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SovereigntyClaimServiceTest {

    private SovereigntyClaimService service;

    @BeforeEach
    void setUp() {
        service = new SovereigntyClaimService(SovereigntyCatalog.p0());
    }

    @Test
    void rejectsClaimOutsideNullOrFarReach() {
        SovereigntyRejectedException high = assertThrows(
                SovereigntyRejectedException.class,
                () -> service.claim("fleet-1", "sys-core-01", UUID.randomUUID().toString())
        );
        assertEquals("REGION_DENIED", high.code());

        SovereigntyRejectedException wormhole = assertThrows(
                SovereigntyRejectedException.class,
                () -> service.claim("fleet-1", "wh-shallow-01", UUID.randomUUID().toString())
        );
        assertEquals("SOVEREIGNTY_DENIED", wormhole.code());
    }

    @Test
    void allowsClaimInNullSecAfterSurveyComplete() {
        service.completeSurvey("fleet-1", "sys-null-01", UUID.randomUUID().toString());
        SovereigntyClaim claim = service.claim("fleet-1", "sys-null-01", UUID.randomUUID().toString());
        assertEquals("fleet-1", claim.fleetId());
        assertEquals("sys-null-01", claim.systemId());
        assertEquals(SovereigntyClaimStatus.HELD, claim.status());
    }

    @Test
    void rejectsClaimWithoutSurvey() {
        SovereigntyRejectedException ex = assertThrows(
                SovereigntyRejectedException.class,
                () -> service.claim("fleet-1", "sys-null-01", UUID.randomUUID().toString())
        );
        assertEquals("SURVEY_REQUIRED", ex.code());
    }

    @Test
    void sameCommandIdDoesNotDoubleClaim() {
        service.completeSurvey("fleet-1", "sys-null-01", UUID.randomUUID().toString());
        String commandId = UUID.randomUUID().toString();
        service.claim("fleet-1", "sys-null-01", commandId);
        service.claim("fleet-1", "sys-null-01", commandId);
        assertEquals(1, service.claimCountForSystem("sys-null-01"));
    }

    @Test
    void maintenanceDeficitShutsDownInOrderWithoutFreeAssets() {
        service.completeSurvey("fleet-1", "sys-null-01", UUID.randomUUID().toString());
        service.claim("fleet-1", "sys-null-01", UUID.randomUUID().toString());
        service.depositMaintenance("sys-null-01", 2, UUID.randomUUID().toString());

        MaintenanceTickResult first = service.tickMaintenance("sys-null-01", 1);
        assertEquals(MaintenancePhase.TAX_MARKET_OFF, first.phase());
        assertEquals(0, first.grantedIsk());
        assertEquals(0, first.grantedItems());

        MaintenanceTickResult second = service.tickMaintenance("sys-null-01", 1);
        assertEquals(MaintenancePhase.INDUSTRY_RESOURCE_OFF, second.phase());

        MaintenanceTickResult third = service.tickMaintenance("sys-null-01", 1);
        assertEquals(MaintenancePhase.CONTESTABLE, third.phase());
        assertTrue(service.require("sys-null-01").contestable());
    }
}
