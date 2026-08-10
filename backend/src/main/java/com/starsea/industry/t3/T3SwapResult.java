package com.starsea.industry.t3;

public record T3SwapResult(
        String instanceId,
        String removedSubsystemId,
        String installedSubsystemId,
        long recoveredQuantity,
        long fullSubsystemValue,
        String commandId
) {
}
