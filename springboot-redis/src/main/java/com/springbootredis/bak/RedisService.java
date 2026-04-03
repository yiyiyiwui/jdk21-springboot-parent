//package com.springbootredis.bak;
//
//import lombok.RequiredArgsConstructor;
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.stereotype.Service;
//
//import java.time.Duration;
//import java.util.List;
//import java.util.Map;
//import java.util.Optional;
//import java.util.Set;
//
///**
// * Redis Service - JDK21 使用 Duration 替代 TimeUnit + long 组合
// */
//@Service
//@RequiredArgsConstructor
//public class RedisService {
//
//    private final RedisTemplate<String, Object> redisTemplate;
//
//    // ==================== String ====================
//
//    public void set(String key, Object value) {
//        redisTemplate.opsForValue().set(key, value);
//    }
//
//    public void set(String key, Object value, Duration ttl) {
//        redisTemplate.opsForValue().set(key, value, ttl);
//    }
//
//    public Optional<Object> get(String key) {
//        // JDK21 推荐返回 Optional，避免 NPE
//        return Optional.ofNullable(redisTemplate.opsForValue().get(key));
//    }
//
//    public boolean delete(String key) {
//        return Boolean.TRUE.equals(redisTemplate.delete(key));
//    }
//
//    public long increment(String key, long delta) {
//        Long result = redisTemplate.opsForValue().increment(key, delta);
//        return result != null ? result : 0L;
//    }
//
//    public boolean hasKey(String key) {
//        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
//    }
//
//    // ==================== Hash ====================
//
//    public void hSet(String key, String field, Object value) {
//        redisTemplate.opsForHash().put(key, field, value);
//    }
//
//    public Optional<Object> hGet(String key, String field) {
//        return Optional.ofNullable(redisTemplate.opsForHash().get(key, field));
//    }
//
//    public Map<Object, Object> hGetAll(String key) {
//        return redisTemplate.opsForHash().entries(key);
//    }
//
//    public void hSetAll(String key, Map<String, Object> map) {
//        redisTemplate.opsForHash().putAll(key, map);
//    }
//
//    // ==================== List ====================
//
//    public void lPush(String key, Object value) {
//        redisTemplate.opsForList().leftPush(key, value);
//    }
//
//    public void rPush(String key, Object value) {
//        redisTemplate.opsForList().rightPush(key, value);
//    }
//
//    public Optional<Object> lPop(String key) {
//        return Optional.ofNullable(redisTemplate.opsForList().leftPop(key));
//    }
//
//    public List<Object> lRange(String key, long start, long end) {
//        List<Object> result = redisTemplate.opsForList().range(key, start, end);
//        return result != null ? result : List.of();
//    }
//
//    // ==================== Set ====================
//
//    public void sAdd(String key, Object... values) {
//        redisTemplate.opsForSet().add(key, values);
//    }
//
//    public Set<Object> sMembers(String key) {
//        Set<Object> result = redisTemplate.opsForSet().members(key);
//        return result != null ? result : Set.of();
//    }
//
//    public boolean sIsMember(String key, Object value) {
//        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, value));
//    }
//
//    // ==================== ZSet ====================
//
//    public void zAdd(String key, Object value, double score) {
//        redisTemplate.opsForZSet().add(key, value, score);
//    }
//
//    public Set<Object> zReverseRange(String key, long start, long end) {
//        Set<Object> result = redisTemplate.opsForZSet().reverseRange(key, start, end);
//        return result != null ? result : Set.of();
//    }
//
//    public Double zScore(String key, Object value) {
//        return redisTemplate.opsForZSet().score(key, value);
//    }
//
//    // ==================== 分布式锁 ====================
//
//    public boolean tryLock(String lockKey, String requestId, Duration expire) {
//        return Boolean.TRUE.equals(
//                redisTemplate.opsForValue().setIfAbsent(lockKey, requestId, expire));
//    }
//
//    public boolean releaseLock(String lockKey, String requestId) {
//        return get(lockKey)
//                .filter(requestId::equals)
//                .map(v -> delete(lockKey))
//                .orElse(false);
//    }
//}