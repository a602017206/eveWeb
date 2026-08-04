package com.starsea.shared.command;

import java.util.function.Supplier;

/**
 * 写命令的短时互斥端口。
 *
 * <p>锁只降低同一玩家并发请求的冲突概率；最终正确性仍由 MySQL 唯一键和乐观版本更新保证。</p>
 */
interface CommandLock {
    <T> T withLock(String lockKey, Supplier<T> action);
}
