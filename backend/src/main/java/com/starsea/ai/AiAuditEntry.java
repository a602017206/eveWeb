package com.starsea.ai;

public record AiAuditEntry(
        String pilotId,
        String inputHash,
        String outputHash,
        String status,
        String provider
) {
}
