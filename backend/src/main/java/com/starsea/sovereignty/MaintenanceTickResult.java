package com.starsea.sovereignty;

public record MaintenanceTickResult(
        String systemId,
        MaintenancePhase phase,
        long grantedIsk,
        long grantedItems,
        int maintenanceRemaining
) {
}
