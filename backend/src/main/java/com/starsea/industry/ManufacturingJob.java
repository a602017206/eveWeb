package com.starsea.industry;

public record ManufacturingJob(
        String jobId,
        String ownerId,
        String blueprintInstanceId,
        String facilityId,
        String outputItemId,
        long outputQuantity,
        JobStatus status,
        String startCommandId,
        String claimCommandId
) {
    ManufacturingJob withStatus(JobStatus next) {
        return new ManufacturingJob(
                jobId,
                ownerId,
                blueprintInstanceId,
                facilityId,
                outputItemId,
                outputQuantity,
                next,
                startCommandId,
                claimCommandId
        );
    }

    ManufacturingJob claimed(String commandId) {
        return new ManufacturingJob(
                jobId,
                ownerId,
                blueprintInstanceId,
                facilityId,
                outputItemId,
                outputQuantity,
                JobStatus.CLAIMED,
                startCommandId,
                commandId
        );
    }
}
