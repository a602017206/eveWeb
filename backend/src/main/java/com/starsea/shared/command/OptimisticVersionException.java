package com.starsea.shared.command;

/**
 * 客户端基于旧快照提交命令时抛出，防止覆盖更新后的权威状态。
 */
public class OptimisticVersionException extends RuntimeException {
    public OptimisticVersionException(long expectedVersion, long actualVersion) {
        super("expected version %d does not match actual version %d".formatted(expectedVersion, actualVersion));
    }
}
