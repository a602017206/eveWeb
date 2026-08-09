package com.starsea.industry.planetary;

public record UplinkResult(
        String extractorId,
        String ownerId,
        String itemId,
        long quantity,
        long remaining,
        String commandId
) {
}
