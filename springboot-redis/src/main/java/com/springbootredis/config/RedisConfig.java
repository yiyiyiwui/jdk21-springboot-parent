package com.springbootredis.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.scripting.support.StaticScriptSource;

/**
 * Redis 配置类
 *
 * 配置两种 Template：
 *   - StringRedisTemplate：key/value 都是 String，最常用，性能最好
 *   - RedisTemplate<String, Object>：value 支持 Java 对象（JSON 序列化）
 *
 * 配置常用 Lua 脚本 Bean，注入后直接复用，避免重复定义。
 */
@Configuration
public class RedisConfig {

    /**
     * 通用 RedisTemplate（value 使用 JSON 序列化，支持存储任意 Java 对象）
     *
     * 为什么不用默认的 JdkSerializationRedisSerializer？
     *   - JDK 序列化的 value 在 redis-cli 里看是乱码，不可读
     *   - JSON 序列化可读性好，且跨语言兼容
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        // key 使用 String 序列化（可读）
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);

        // value 使用 JSON 序列化（存储 Java 对象时自动转 JSON）
        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer();
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);

        template.afterPropertiesSet();
        return template;
    }

    // ════════════════════════════════════════════════════════
    // Lua 脚本 Bean（原子操作，避免竞态条件）
    // Lua 脚本在 Redis 服务端原子执行，中间不会被其他命令打断
    // ════════════════════════════════════════════════════════

    /**
     * 分布式锁释放脚本
     *
     * 原子性检查：只有当前锁的持有者才能释放，防止误删他人的锁
     * 逻辑：if get(key) == value then del(key) return 1 else return 0
     */
    @Bean("unlockScript")
    public DefaultRedisScript<Long> unlockScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new StaticScriptSource("""
                if redis.call('get', KEYS[1]) == ARGV[1]
                then
                    return redis.call('del', KEYS[1])
                else
                    return 0
                end
                """));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 库存扣减脚本（原子 check-and-decrement）
     *
     * 逻辑：检查库存 > 0 才扣减，防止超卖
     * 返回：1=扣减成功，0=库存不足，-1=key不存在
     */
    @Bean("stockDeductScript")
    public DefaultRedisScript<Long> stockDeductScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new StaticScriptSource("""
                local stock = redis.call('get', KEYS[1])
                if stock == false then return -1 end
                if tonumber(stock) <= 0 then return 0 end
                redis.call('decr', KEYS[1])
                return 1
                """));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 积分兑换脚本（原子检查余额并扣减）
     *
     * 逻辑：检查积分余额 >= cost 才扣减
     * 返回：扣减后余额（>=0），-1=余额不足
     */
    @Bean("pointsExchangeScript")
    public DefaultRedisScript<Long> pointsExchangeScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new StaticScriptSource("""
                local points = tonumber(redis.call('get', KEYS[1]) or '0')
                local cost   = tonumber(ARGV[1])
                if points < cost then return -1 end
                return redis.call('decrby', KEYS[1], cost)
                """));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 滑动窗口限流脚本
     *
     * 逻辑：
     *   1. 移除窗口外的旧请求记录
     *   2. 统计窗口内请求数
     *   3. 若 < limit，记录本次请求时间戳并返回剩余配额
     *   4. 若 >= limit，返回 0（被限流）
     *
     * KEYS[1]=限流key, ARGV[1]=窗口大小(ms), ARGV[2]=限流阈值, ARGV[3]=当前时间戳(ms)
     */
    @Bean("slidingWindowScript")
    public DefaultRedisScript<Long> slidingWindowScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new StaticScriptSource("""
                local key       = KEYS[1]
                local window    = tonumber(ARGV[1])
                local limit     = tonumber(ARGV[2])
                local now       = tonumber(ARGV[3])
                local clearBefore = now - window
                redis.call('zremrangebyscore', key, '-inf', clearBefore)
                local count = redis.call('zcard', key)
                if count < limit then
                    redis.call('zadd', key, now, now)
                    redis.call('pexpire', key, window)
                    return limit - count - 1
                end
                return -1
                """));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 布隆过滤器检查+写入脚本（基于 Bitmap 模拟简单布隆过滤器）
     *
     * 生产环境建议使用 RedisBloom 模块或 Redisson RBloomFilter，
     * 此处用多个 SETBIT 模拟，演示原理。
     *
     * KEYS[1]=布隆key, ARGV[1..n]=哈希槽位
     * 返回：0=不存在（一定不存在），1=可能存在
     */
    @Bean("bloomCheckScript")
    public DefaultRedisScript<Long> bloomCheckScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new StaticScriptSource("""
                for i = 1, #ARGV do
                    if redis.call('getbit', KEYS[1], ARGV[i]) == 0 then
                        return 0
                    end
                end
                return 1
                """));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 布隆过滤器写入脚本
     *
     * KEYS[1]=布隆key, ARGV[1..n]=哈希槽位
     */
    @Bean("bloomSetScript")
    public DefaultRedisScript<Long> bloomSetScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new StaticScriptSource("""
                for i = 1, #ARGV do
                    redis.call('setbit', KEYS[1], ARGV[i], 1)
                end
                return 1
                """));
        script.setResultType(Long.class);
        return script;
    }
}