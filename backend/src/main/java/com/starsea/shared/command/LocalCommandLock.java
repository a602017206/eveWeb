package com.starsea.shared.command;

import java.util.function.Supplier;

/** 无 Redis 的单元测试/原型锁；不提供跨进程互斥，不能用于 db 生产配置。 */
final class LocalCommandLock implements CommandLock {
    @Override
    public <T> T withLock(String lockKey, Supplier<T> action) {
        return action.get();
    }
}
