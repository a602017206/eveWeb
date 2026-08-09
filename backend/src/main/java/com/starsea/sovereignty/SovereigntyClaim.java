package com.starsea.sovereignty;

public record SovereigntyClaim(
        String claimId,
        String systemId,
        String fleetId,
        SovereigntyClaimStatus status,
        boolean contestable,
        String commandId
) {
}
