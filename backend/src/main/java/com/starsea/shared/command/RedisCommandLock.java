package com.starsea.shared.command;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/**
 * Redis SET NX 短锁。
 *
 * <p>释放操作通过 Lua 比对随机令牌，避免过期后新持有者的锁被旧请求误删。</p>
 */
final class RedisCommandLock implements CommandLock {
    private static final Duration LOCK_TTL = Duration.ofSeconds(5);
    private static final DefaultRedisScript<Long> RELEASE_IF_OWNER = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) end return 0",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    RedisCommandLock(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public <T> T withLock(String lockKey, Supplier<T> action) {
        var token = UUID.randomUUID().toString();
        var acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, token, LOCK_TTL);
        if (!Boolean.TRUE.equals(acquired)) {
            throw new CommandLockedException();
        }

        try {
            return action.get();
        } finally {
            redisTemplate.execute(RELEASE_IF_OWNER, List.of(lockKey), token);
        }
    }
}
