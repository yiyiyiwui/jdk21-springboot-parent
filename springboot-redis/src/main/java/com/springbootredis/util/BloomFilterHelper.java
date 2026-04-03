package com.springbootredis.util;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 布隆过滤器工具类（基于 Redis Bitmap 模拟）
 *
 * 原理：
 *   - 用 k 个哈希函数将元素映射到 Bitmap 的 k 个位置
 *   - 添加时：将 k 个位置都置 1
 *   - 查询时：若 k 个位置都为 1 → 可能存在；有一个为 0 → 一定不存在
 *
 * 特点：
 *   - 误判率（False Positive）约 1%（可通过增加 bit 数和哈希数降低）
 *   - 一定不会漏判（False Negative = 0）
 *   - 不支持删除
 *
 * 生产环境建议使用 RedisBloom 模块（redis-stack）或 Redisson RBloomFilter
 */
@Component
public class BloomFilterHelper {

    private static final int   HASH_COUNT  = 4;        // 哈希函数个数
    private static final long  BIT_SIZE    = 1 << 24;  // Bitmap 大小（约16MB，1600万位）

    private final StringRedisTemplate    redis;
    private final DefaultRedisScript<Long> checkScript;
    private final DefaultRedisScript<Long> setScript;

    public BloomFilterHelper(
            StringRedisTemplate redis,
            @Qualifier("bloomCheckScript") DefaultRedisScript<Long> checkScript,
            @Qualifier("bloomSetScript")  DefaultRedisScript<Long> setScript) {
        this.redis       = redis;
        this.checkScript = checkScript;
        this.setScript   = setScript;
    }

    /**
     * 向布隆过滤器添加元素
     *
     * @param key     Redis Bitmap key（如 bloom:email）
     * @param value   要添加的值（如邮箱地址）
     */
    public void add(String key, String value) {
        List<String> slots = getHashSlots(value);
        redis.execute(setScript, List.of(key), slots.toArray());
    }

    /**
     * 检查元素是否可能存在于布隆过滤器
     *
     * @return true=可能存在（有误判），false=一定不存在
     */
    public boolean mightContain(String key, String value) {
        List<String> slots = getHashSlots(value);
        Long result = redis.execute(checkScript, List.of(key), slots.toArray());
        return result != null && result == 1L;
    }

    /**
     * 计算元素的 k 个哈希槽位
     *
     * 使用不同种子的哈希函数，模拟多个独立哈希
     */
    private List<String> getHashSlots(String value) {
        List<String> slots = new ArrayList<>(HASH_COUNT);
        for (int i = 0; i < HASH_COUNT; i++) {
            long hash = murmurHash(value, i * 2654435761L);
            slots.add(String.valueOf(Math.abs(hash) % BIT_SIZE));
        }
        return slots;
    }

    /**
     * 模拟 MurmurHash（简化版），生成均匀分布的哈希值
     */
    private long murmurHash(String value, long seed) {
        long h = seed;
        for (char c : value.toCharArray()) {
            h ^= c;
            h *= 0xff51afd7ed558ccdL;
            h ^= h >>> 33;
        }
        return h;
    }
}