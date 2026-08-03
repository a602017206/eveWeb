package com.starsea.shared.command;

public class OptimisticVersionException extends RuntimeException {
    public OptimisticVersionException(long expectedVersion, long actualVersion) {
        super("expected version %d does not match actual version %d".formatted(expectedVersion, actualVersion));
    }
}
