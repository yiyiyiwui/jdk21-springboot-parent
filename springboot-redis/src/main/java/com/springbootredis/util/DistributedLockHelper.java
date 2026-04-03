package com.springbootredis.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 分布式锁工具类（基于 Redis SET NX + Lua 释放）
 *
 * 核心要点：
 *   1. SET key value NX PX ttl：原子性加锁，NX=不存在时才设置，PX=毫秒过期
 *   2. value 用唯一 UUID：防止加锁和释放时混淆（A 加的锁不能被 B 释放）
 *   3. Lua 原子释放：检查 value 和 del 必须是原子操作，避免锁过期后误删
 *   4. 锁续期（看门狗）：业务耗时超过锁 TTL 时自动续期（生产建议用 Redisson）
 *
 * 生产环境强烈建议使用 Redisson 的 RLock，已处理好所有边界情况。
 */
@Component
@Slf4j
public class DistributedLockHelper {

    private final StringRedisTemplate        redis;
    private final DefaultRedisScript<Long>   unlockScript;

    public DistributedLockHelper(
            StringRedisTemplate redis,
            @Qualifier("unlockScript") DefaultRedisScript<Long> unlockScript) {
        this.redis        = redis;
        this.unlockScript = unlockScript;
    }

    /**
     * 尝试加锁（非阻塞，立即返回结果）
     *
     * @param lockKey    锁的 Redis key
     * @param ttlSeconds 锁的过期时间（秒），防止死锁
     * @return 锁的唯一 token（用于释放锁），null 表示加锁失败
     */
    public String tryLock(String lockKey, long ttlSeconds) {
        String token = UUID.randomUUID().toString().replace("-", "");
        // SET lockKey token NX PX ttlMillis
        // NX = only set if Not eXists（原子性）
        Boolean ok = redis.opsForValue().setIfAbsent(lockKey, token, ttlSeconds, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok) ? token : null;
    }

    /**
     * 尝试加锁（阻塞，在超时时间内自旋重试）
     *
     * @param lockKey      锁 key
     * @param ttlSeconds   锁过期时间
     * @param waitSeconds  最长等待时间
     * @return token，null 表示等待超时仍未获取到锁
     */
    public String tryLockWithWait(String lockKey, long ttlSeconds, long waitSeconds) throws InterruptedException {
        long deadline = System.currentTimeMillis() + waitSeconds * 1000;
        while (System.currentTimeMillis() < deadline) {
            String token = tryLock(lockKey, ttlSeconds);
            if (token != null) return token;
            // 随机 sleep 50-100ms 再重试，避免所有线程同时重试（惊群）
            Thread.sleep(50 + (long)(Math.random() * 50));
        }
        return null;
    }

    /**
     * 释放锁（Lua 原子操作：校验 token 后再删除）
     *
     * @param lockKey 锁 key
     * @param token   加锁时返回的 token（确保只有加锁者才能释放）
     * @return true=释放成功，false=锁已过期或被他人持有
     */
    public boolean unlock(String lockKey, String token) {
        Long result = redis.execute(unlockScript, List.of(lockKey), token);
        boolean ok = Long.valueOf(1L).equals(result);
        if (!ok) log.warn("[分布式锁] 释放失败（锁已过期或被他人持有），key={}", lockKey);
        return ok;
    }

    /**
     * 便捷方法：加锁后执行业务，自动释放锁
     *
     * @param lockKey    锁 key
     * @param ttlSeconds 锁过期时间
     * @param task       加锁后要执行的业务逻辑
     * @return 业务返回值，null 表示未获取到锁
     */
    public <T> T executeWithLock(String lockKey, long ttlSeconds, Supplier<T> task) {
        String token = tryLock(lockKey, ttlSeconds);
        if (token == null) {
            log.warn("[分布式锁] 获取锁失败，key={}", lockKey);
            return null;
        }
        try {
            return task.get();
        } finally {
            unlock(lockKey, token);
        }
    }
}