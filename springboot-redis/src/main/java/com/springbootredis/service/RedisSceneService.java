package com.springbootredis.service;

import com.springbootredis.constant.RedisKeys;
import com.springbootredis.util.BloomFilterHelper;
import com.springbootredis.util.DistributedLockHelper;
import com.springbootredis.util.RedisResultStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.*;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Redis 所有场景 Service
 *
 * 涵盖 16 种 Redis 核心使用场景：
 *  1.  缓存（String）
 *  2.  计数器（INCR）
 *  3.  分布式锁（SET NX + Lua）
 *  4.  限流（固定窗口 + 滑动窗口）
 *  5.  排行榜（ZSet）
 *  6.  签到与位图（Bitmap）
 *  7.  布隆过滤器（Bitmap 模拟）
 *  8.  地理位置（GEO）
 *  9.  实时发布订阅（Pub/Sub）
 *  10. Lua 脚本（原子操作）
 *  11. 分布式唯一 ID（INCR）
 *  12. Session / Token
 *  13. 延迟队列（ZSet 模拟）
 *  14. 购物车（Hash）
 *  15. 数据持久化信息查询
 *  16. 热点数据预热 + 缓存穿透/击穿/雪崩防护
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisSceneService {

    private final StringRedisTemplate                    redis;
    private final RedisTemplate<String, Object>          objectRedis;
    private final RedisResultStore                       store;
    private final DistributedLockHelper                  lockHelper;
    private final BloomFilterHelper                      bloomHelper;

    @Qualifier("stockDeductScript")
    private final DefaultRedisScript<Long>               stockDeductScript;

    @Qualifier("pointsExchangeScript")
    private final DefaultRedisScript<Long>               pointsExchangeScript;

    @Qualifier("slidingWindowScript")
    private final DefaultRedisScript<Long>               slidingWindowScript;

    // ════════════════════════════════════════════════════════
    // 场景 1：缓存（Cache-Aside 模式）
    // 先查缓存，缓存未命中则查数据库，再写入缓存
    // ════════════════════════════════════════════════════════

    /**
     * 设置用户缓存（模拟写数据库后同步写缓存）
     * TTL 使用随机值（基础5min ± 随机1min），防止大量 Key 同时过期（缓存雪崩）
     */
    public Map<String, Object> cacheSet(String userId, String userData) {
        String key = RedisKeys.CACHE_USER + userId;
        // 随机 TTL：300~360 秒，防缓存雪崩
        long ttl = 300 + (long)(Math.random() * 60);
        redis.opsForValue().set(key, userData, ttl, TimeUnit.SECONDS);
        store.ok("缓存", "SET " + key, userData, "OK，TTL=" + ttl + "s");
        return Map.of("key", key, "value", userData, "ttl", ttl, "desc", "缓存写入成功，TTL随机防雪崩");
    }

    /**
     * 读取用户缓存（Cache-Aside 读取逻辑）
     */
    public Map<String, Object> cacheGet(String userId) {
        String key   = RedisKeys.CACHE_USER + userId;
        String value = redis.opsForValue().get(key);
        Long   ttl   = redis.getExpire(key, TimeUnit.SECONDS);
        boolean hit  = value != null;
        store.ok("缓存", "GET " + key, userId, hit ? "命中: " + value : "未命中（需查DB）");
        return Map.of(
                "key",   key,
                "value", value != null ? value : "MISS",
                "hit",   hit,
                "ttl",   ttl != null ? ttl : -1,
                "desc",  hit ? "缓存命中，直接返回" : "缓存未命中，应去查数据库再回填缓存"
        );
    }

    /**
     * 删除缓存（数据库更新后主动删除缓存，下次读取时重建）
     */
    public Map<String, Object> cacheDel(String userId) {
        String key = RedisKeys.CACHE_USER + userId;
        Boolean ok = redis.delete(key);
        store.ok("缓存", "DEL " + key, userId, ok ? "已删除" : "key不存在");
        return Map.of("key", key, "deleted", ok, "desc", "缓存删除，下次读取将重建缓存");
    }

    // ════════════════════════════════════════════════════════
    // 场景 2：计数器
    // INCR 原子自增，天然线程安全，不会出现并发问题
    // ════════════════════════════════════════════════════════

    /** 文章阅读数 +1 */
    public Map<String, Object> incrView(String articleId) {
        String key   = RedisKeys.COUNTER_VIEW + articleId;
        Long   count = redis.opsForValue().increment(key);
        store.ok("计数器", "INCR " + key, articleId, count + " 次阅读");
        return Map.of("key", key, "count", count, "desc", "原子自增，线程安全，当前阅读数：" + count);
    }

    /** 批量查询多篇文章阅读数 */
    public Map<String, Object> batchGetViews(List<String> articleIds) {
        List<String> keys  = articleIds.stream().map(id -> RedisKeys.COUNTER_VIEW + id).toList();
        List<String> vals  = redis.opsForValue().multiGet(keys);
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < articleIds.size(); i++) {
            result.put(articleIds.get(i), vals != null ? (vals.get(i) != null ? vals.get(i) : "0") : "0");
        }
        store.ok("计数器", "MGET", articleIds.toString(), result.toString());
        return Map.of("views", result, "desc", "MGET批量查询，减少网络往返次数");
    }

    /** 网站 PV 统计（当天） */
    public Map<String, Object> incrPv() {
        String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String key   = RedisKeys.COUNTER_PV + ":" + today;
        Long   pv    = redis.opsForValue().increment(key);
        // 当天结束自动过期（3天后过期，保留历史）
        redis.expire(key, 3, TimeUnit.DAYS);
        store.ok("计数器", "INCR PV " + today, "页面访问", "今日PV=" + pv);
        return Map.of("date", today, "pv", pv, "desc", "今日网站 PV：" + pv);
    }

    // ════════════════════════════════════════════════════════
    // 场景 3：分布式锁
    // 防止多个服务实例同时执行同一业务（如重复支付、超卖）
    // ════════════════════════════════════════════════════════

    /** 尝试获取支付锁（防重复支付） */
    public Map<String, Object> acquirePayLock(String orderId) {
        String key   = RedisKeys.LOCK_PAY + orderId;
        String token = lockHelper.tryLock(key, 30); // 30秒过期
        if (token != null) {
            store.ok("分布式锁", "LOCK " + key, orderId, "加锁成功，token=" + token.substring(0, 8) + "...");
            return Map.of("locked", true,  "token", token, "key", key,
                    "desc", "加锁成功！30秒内重复支付请求将被拒绝");
        } else {
            store.fail("分布式锁", "LOCK " + key, orderId, "加锁失败，已有其他请求持有锁");
            return Map.of("locked", false, "token", "", "key", key,
                    "desc", "加锁失败！该订单正在支付中，请勿重复提交");
        }
    }

    /** 释放支付锁 */
    public Map<String, Object> releasePayLock(String orderId, String token) {
        String  key = RedisKeys.LOCK_PAY + orderId;
        boolean ok  = lockHelper.unlock(key, token);
        store.ok("分布式锁", "UNLOCK " + key, token.substring(0, 8) + "...", ok ? "释放成功" : "释放失败（token不匹配）");
        return Map.of("released", ok, "key", key,
                "desc", ok ? "锁已释放，其他请求可以继续" : "释放失败，token 不匹配（防止误删他人锁）");
    }

    // ════════════════════════════════════════════════════════
    // 场景 4：限流
    // 固定窗口（简单）+ 滑动窗口（精确，基于 ZSet + Lua）
    // ════════════════════════════════════════════════════════

    /** 固定窗口限流（1分钟内最多 10 次） */
    public Map<String, Object> rateLimitFixed(String userId, String api) {
        String key    = RedisKeys.RATE_LIMIT + userId + ":" + api;
        Long   count  = redis.opsForValue().increment(key);
        // 第一次请求时设置 1 分钟过期（固定窗口）
        if (count == 1) redis.expire(key, 60, TimeUnit.SECONDS);
        Long ttl    = redis.getExpire(key, TimeUnit.SECONDS);
        int  limit  = 10;
        boolean pass = count <= limit;
        store.ok("限流", "INCR " + key, api, (pass ? "✅通过" : "❌限流") + " count=" + count + "/" + limit);
        return Map.of(
                "pass",      pass,
                "count",     count,
                "limit",     limit,
                "remaining", Math.max(0, limit - count),
                "resetIn",   ttl != null ? ttl : 60,
                "desc",      pass ? "请求通过（" + count + "/" + limit + "）" : "触发限流！1分钟内超过" + limit + "次"
        );
    }

    /** 滑动窗口限流（60秒内最多 5 次，基于 ZSet + Lua，更精确） */
    public Map<String, Object> rateLimitSliding(String userId) {
        String key      = RedisKeys.RATE_SLIDING + userId;
        long   now      = System.currentTimeMillis();
        long   window   = 60_000L; // 60秒窗口（毫秒）
        int    limit    = 5;
        Long   remaining = redis.execute(slidingWindowScript, List.of(key),
                String.valueOf(window), String.valueOf(limit), String.valueOf(now));
        boolean pass = remaining != null && remaining >= 0;
        store.ok("限流", "滑动窗口 " + key, userId, (pass ? "✅通过" : "❌限流") + " remaining=" + remaining);
        return Map.of(
                "pass",      pass,
                "remaining", pass ? remaining : 0,
                "limit",     limit,
                "window",    "60秒",
                "desc",      pass ? "通过，剩余配额：" + remaining : "触发限流！60秒滑动窗口内超过" + limit + "次"
        );
    }

    // ════════════════════════════════════════════════════════
    // 场景 5：排行榜（ZSet）
    // ZSet 按 score 自动排序，天然适合排行榜场景
    // ════════════════════════════════════════════════════════

    /** 更新玩家分数（加分） */
    public Map<String, Object> rankAddScore(String player, double score) {
        String key  = RedisKeys.RANK_GAME;
        Double newScore = redis.opsForZSet().incrementScore(key, player, score);
        Long   rank    = redis.opsForZSet().reverseRank(key, player); // 从高到低的排名
        store.ok("排行榜", "ZINCRBY " + key, player + "+" + score, "分数=" + newScore + " 排名=" + (rank != null ? rank + 1 : "?"));
        return Map.of(
                "player",   player,
                "addScore", score,
                "total",    newScore != null ? newScore : 0,
                "rank",     rank != null ? rank + 1 : -1,
                "desc",     player + " 加分 " + score + "，当前总分 " + newScore + "，排名第 " + (rank != null ? rank + 1 : "?")
        );
    }

    /** 获取 Top N 排行榜（带分数） */
    public Map<String, Object> rankTopN(int n) {
        String key = RedisKeys.RANK_GAME;
        Set<ZSetOperations.TypedTuple<String>> top = redis.opsForZSet().reverseRangeWithScores(key, 0, n - 1);
        List<Map<String, Object>> list = new ArrayList<>();
        int rank = 1;
        if (top != null) {
            for (ZSetOperations.TypedTuple<String> t : top) {
                list.add(Map.of("rank", rank++, "player", t.getValue(), "score", t.getScore() != null ? t.getScore() : 0));
            }
        }
        store.ok("排行榜", "ZREVRANGE " + key + " 0 " + (n-1), "Top" + n, "共" + list.size() + "名");
        return Map.of("top", list, "total", redis.opsForZSet().size(key), "desc", "游戏积分 Top" + n + " 排行榜");
    }

    /** 查询玩家排名和分数 */
    public Map<String, Object> rankGetPlayer(String player) {
        String key   = RedisKeys.RANK_GAME;
        Double score = redis.opsForZSet().score(key, player);
        Long   rank  = redis.opsForZSet().reverseRank(key, player);
        Long   total = redis.opsForZSet().size(key);
        store.ok("排行榜", "ZSCORE+ZRANK " + key, player, "rank=" + rank + " score=" + score);
        return Map.of(
                "player", player,
                "score",  score != null ? score : 0,
                "rank",   rank != null ? rank + 1 : -1,
                "total",  total != null ? total : 0,
                "desc",   score != null ? player + " 排名第 " + (rank + 1) + "，分数 " + score : player + " 尚未上榜"
        );
    }

    // ════════════════════════════════════════════════════════
    // 场景 6：签到与位图（Bitmap）
    // 1 个 bit 存储 1 天签到状态，1 年只需 46 字节，极度省空间
    // ════════════════════════════════════════════════════════

    /** 用户签到（今天） */
    public Map<String, Object> checkIn(String userId) {
        String today   = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String key     = RedisKeys.SIGN_USER + userId + ":" + today.substring(0, 6); // 按月存储
        int    dayOfMonth = LocalDate.now().getDayOfMonth();
        // SETBIT key offset 1：将第 dayOfMonth 位设为 1（已签到）
        Boolean already = redis.opsForValue().getBit(key, dayOfMonth);
        redis.opsForValue().setBit(key, dayOfMonth, true);
        redis.expire(key, 35, TimeUnit.DAYS); // 保留35天

        // 统计本月连续签到天数（从今天往前数）
        int streak = calcStreak(key, dayOfMonth);

        store.ok("签到", "SETBIT " + key + " " + dayOfMonth, userId,
                already ? "今日已签到" : "签到成功！连续" + streak + "天");
        return Map.of(
                "userId",   userId,
                "date",     today,
                "alreadyChecked", already,
                "streak",   streak,
                "dayOfMonth", dayOfMonth,
                "desc",     already ? "今日已签到" : "签到成功！本月连续签到 " + streak + " 天"
        );
    }

    /** 查询用户本月签到记录（返回哪些天签了） */
    public Map<String, Object> getCheckInRecord(String userId) {
        String yearMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String key       = RedisKeys.SIGN_USER + userId + ":" + yearMonth;
        int    days      = LocalDate.now().lengthOfMonth();
        List<Integer> signed = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            if (Boolean.TRUE.equals(redis.opsForValue().getBit(key, d))) signed.add(d);
        }
        Long total = redis.execute(
                new org.springframework.data.redis.core.script.DefaultRedisScript<>("return redis.call('bitcount', KEYS[1])", Long.class),
                List.of(key));
        store.ok("签到", "BITCOUNT " + key, userId, "本月签到" + total + "天");
        return Map.of(
                "userId",     userId,
                "yearMonth",  yearMonth,
                "signedDays", signed,
                "totalDays",  total != null ? total : 0,
                "desc",       userId + " 本月已签到 " + (total != null ? total : 0) + " 天，签到日期：" + signed
        );
    }

    /** 统计活跃用户数（每天登录打 bit，BITCOUNT 统计） */
    public Map<String, Object> markActiveUser(String userId) {
        String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String key   = RedisKeys.SIGN_ACTIVE + today;
        // 以 userId 的 hashCode 作为 offset（实际用 userId 数字ID即可）
        int offset = Math.abs(userId.hashCode()) % 10_000_000;
        redis.opsForValue().setBit(key, offset, true);
        redis.expire(key, 7, TimeUnit.DAYS);
        Long activeCount = redis.execute(
                new org.springframework.data.redis.core.script.DefaultRedisScript<>("return redis.call('bitcount', KEYS[1])", Long.class),
                List.of(key));
        store.ok("签到", "SETBIT active " + today, userId, "今日活跃用户≈" + activeCount);
        return Map.of("date", today, "activeUsers", activeCount != null ? activeCount : 0,
                "desc", "今日活跃用户数（位图统计）：约 " + activeCount + " 人");
    }

    private int calcStreak(String key, int today) {
        int streak = 0;
        for (int d = today; d >= 1; d--) {
            if (Boolean.TRUE.equals(redis.opsForValue().getBit(key, d))) streak++;
            else break;
        }
        return streak;
    }

    // ════════════════════════════════════════════════════════
    // 场景 7：布隆过滤器
    // 快速判断"一定不存在"，防缓存穿透，去重检查
    // ════════════════════════════════════════════════════════

    /** 注册邮箱去重检查 */
    public Map<String, Object> bloomCheckEmail(String email) {
        boolean exists = bloomHelper.mightContain(RedisKeys.BLOOM_EMAIL, email);
        store.ok("布隆过滤器", "BLOOM CHECK email", email, exists ? "可能已注册" : "一定未注册");
        return Map.of(
                "email",    email,
                "exists",   exists,
                "desc",     exists ? "该邮箱可能已注册（需进一步查DB确认，布隆过滤器有约1%误判率）"
                                   : "该邮箱一定未注册（布隆过滤器不会漏判）"
        );
    }

    /** 注册成功后将邮箱写入布隆过滤器 */
    public Map<String, Object> bloomAddEmail(String email) {
        bloomHelper.add(RedisKeys.BLOOM_EMAIL, email);
        store.ok("布隆过滤器", "BLOOM ADD email", email, "已写入");
        return Map.of("email", email, "added", true, "desc", "邮箱已写入布隆过滤器，后续注册检查可快速拦截");
    }

    /** 商品ID缓存穿透防护（查询商品前先过布隆过滤器） */
    public Map<String, Object> bloomCheckProduct(String productId) {
        boolean exists = bloomHelper.mightContain(RedisKeys.BLOOM_PRODUCT_ID, productId);
        store.ok("布隆过滤器", "BLOOM CHECK product", productId, exists ? "可能存在" : "一定不存在→拦截穿透");
        return Map.of(
                "productId", productId,
                "exists",    exists,
                "desc",      exists ? "商品可能存在，继续查缓存/DB" : "商品一定不存在！直接拦截，防止缓存穿透攻击"
        );
    }

    // ════════════════════════════════════════════════════════
    // 场景 8：地理位置（GEO）
    // 存储经纬度，支持附近搜索、距离计算
    // ════════════════════════════════════════════════════════

    /** 更新骑手/司机位置 */
    public Map<String, Object> geoUpdateDriver(String driverId, double lng, double lat) {
        String key = RedisKeys.GEO_DRIVER;
        // GEOADD：以经度、纬度、成员名存储地理位置
        redis.opsForGeo().add(key, new Point(lng, lat), driverId);
        store.ok("地理位置", "GEOADD " + key, driverId + " (" + lng + "," + lat + ")", "位置更新成功");
        return Map.of("driverId", driverId, "lng", lng, "lat", lat, "desc", "骑手位置已更新");
    }

    /** 查询附近 N 公里内的骑手 */
    public Map<String, Object> geoNearbyDrivers(double lng, double lat, double radiusKm) {
        String key = RedisKeys.GEO_DRIVER;
        GeoResults<RedisGeoCommands.GeoLocation<String>> results = redis.opsForGeo().radius(
                key,
                new Circle(new Point(lng, lat), new Distance(radiusKm, Metrics.KILOMETERS)),
                RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                        .includeDistance()  // 返回距离
                        .includeCoordinates() // 返回坐标
                        .sortAscending()    // 由近到远排序
                        .limit(10)          // 最多返回10个
        );
        List<Map<String, Object>> drivers = new ArrayList<>();
        if (results != null) {
            results.getContent().forEach(r -> drivers.add(Map.of(
                    "driverId", r.getContent().getName(),
                    "distance", String.format("%.2fkm", r.getDistance().getValue()),
                    "lng",      r.getContent().getPoint() != null ? r.getContent().getPoint().getX() : 0,
                    "lat",      r.getContent().getPoint() != null ? r.getContent().getPoint().getY() : 0
            )));
        }
        store.ok("地理位置", "GEORADIUS", lng + "," + lat + " r=" + radiusKm + "km", "附近" + drivers.size() + "个骑手");
        return Map.of("drivers", drivers, "count", drivers.size(), "radius", radiusKm + "km",
                "desc", radiusKm + "km 范围内共 " + drivers.size() + " 个骑手");
    }

    /** 计算两点间距离 */
    public Map<String, Object> geoDistance(String member1, String member2) {
        String   key  = RedisKeys.GEO_DRIVER;
        Distance dist = redis.opsForGeo().distance(key, member1, member2, Metrics.KILOMETERS);
        String   result = dist != null ? String.format("%.3fkm", dist.getValue()) : "无法计算（成员不存在）";
        store.ok("地理位置", "GEODIST", member1 + " <-> " + member2, result);
        return Map.of("member1", member1, "member2", member2, "distance", result,
                "desc", member1 + " 到 " + member2 + " 的距离：" + result);
    }

    // ════════════════════════════════════════════════════════
    // 场景 9：发布订阅（Pub/Sub）
    // 实时消息广播（注意：Redis Pub/Sub 不持久化，消费者离线会丢消息）
    // ════════════════════════════════════════════════════════

    /** 发布系统通知（广播给所有订阅者） */
    public Map<String, Object> publish(String channel, String message) {
        Long receivers = redis.convertAndSend(channel, message);
        store.ok("发布订阅", "PUBLISH " + channel, message, "已推送给 " + receivers + " 个订阅者");
        return Map.of(
                "channel",   channel,
                "message",   message,
                "receivers", receivers,
                "desc",      "消息已发布，" + receivers + " 个在线订阅者收到"
        );
    }

    // ════════════════════════════════════════════════════════
    // 场景 10：Lua 脚本（原子操作）
    // ════════════════════════════════════════════════════════

    /** 库存扣减（Lua 原子操作，防超卖） */
    public Map<String, Object> luaDeductStock(String itemId) {
        String key    = RedisKeys.LUA_STOCK + itemId;
        // 确保 key 存在（初始化库存为 10）
        redis.opsForValue().setIfAbsent(key, "10");
        Long result = redis.execute(stockDeductScript, List.of(key));
        String current = redis.opsForValue().get(key);
        String desc = switch ((result != null ? result.intValue() : -2)) {
            case  1  -> "✅ 扣减成功！剩余库存：" + current;
            case  0  -> "❌ 库存不足！无法购买";
            case -1  -> "❌ 商品不存在";
            default  -> "未知错误";
        };
        store.ok("Lua脚本", "LUA stockDeduct " + key, itemId, desc);
        return Map.of("itemId", itemId, "result", result, "stock", current != null ? current : "0",
                "success", result != null && result == 1L, "desc", desc);
    }

    /** 初始化/重置商品库存 */
    public Map<String, Object> luaInitStock(String itemId, int stock) {
        String key = RedisKeys.LUA_STOCK + itemId;
        redis.opsForValue().set(key, String.valueOf(stock));
        store.ok("Lua脚本", "SET stock " + key, String.valueOf(stock), "库存初始化为" + stock);
        return Map.of("itemId", itemId, "stock", stock, "desc", "库存初始化为 " + stock);
    }

    /** 积分兑换（Lua 原子检查余额并扣减） */
    public Map<String, Object> luaExchangePoints(String userId, int cost) {
        String key    = RedisKeys.LUA_POINTS + userId;
        redis.opsForValue().setIfAbsent(key, "100"); // 初始化 100 积分
        Long remain = redis.execute(pointsExchangeScript, List.of(key), String.valueOf(cost));
        boolean ok  = remain != null && remain >= 0;
        store.ok("Lua脚本", "LUA pointsExchange " + key, "cost=" + cost, ok ? "成功，剩余" + remain : "余额不足");
        return Map.of("userId", userId, "cost", cost,
                "remain", remain != null ? remain : -1,
                "success", ok,
                "desc", ok ? "兑换成功！消耗 " + cost + " 积分，剩余 " + remain + " 积分" : "积分不足！当前积分不够 " + cost);
    }

    // ════════════════════════════════════════════════════════
    // 场景 11：分布式唯一 ID（INCR）
    // 全局自增，保证唯一且趋势递增，可拼接日期生成订单号
    // ════════════════════════════════════════════════════════

    /** 生成订单 ID（日期 + Redis 自增序列，趋势递增） */
    public Map<String, Object> generateOrderId() {
        String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String key   = RedisKeys.UID_ORDER + today;
        Long   seq   = redis.opsForValue().increment(key);
        // 第一次时设置过期（第二天后过期，避免 key 堆积）
        if (seq == 1) redis.expire(key, 2, TimeUnit.DAYS);
        // 格式：ORD + 日期8位 + 序列号6位（左补零）
        String orderId = "ORD" + today + String.format("%06d", seq);
        store.ok("分布式唯一ID", "INCR " + key, "生成订单号", orderId);
        return Map.of("orderId", orderId, "seq", seq, "date", today,
                "desc", "分布式唯一订单号：" + orderId + "（今日第 " + seq + " 单）");
    }

    /** 生成通用业务 ID */
    public Map<String, Object> generateBizId(String bizType) {
        String key = RedisKeys.UID_BIZ + bizType;
        Long   id  = redis.opsForValue().increment(key);
        String bizId = bizType.toUpperCase() + String.format("%010d", id);
        store.ok("分布式唯一ID", "INCR " + key, bizType, bizId);
        return Map.of("bizType", bizType, "id", id, "bizId", bizId,
                "desc", "业务唯一ID：" + bizId);
    }

    // ════════════════════════════════════════════════════════
    // 场景 12：Session / Token
    // 存储用户登录态，设置 TTL 实现自动过期
    // ════════════════════════════════════════════════════════

    /** 用户登录，生成 Token 存 Redis */
    public Map<String, Object> sessionLogin(String userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        String key   = RedisKeys.SESSION_TOKEN + token;
        // 存储用户信息（实际存完整的用户信息 JSON）
        redis.opsForValue().set(key, "{\"userId\":\"" + userId + "\",\"loginTime\":" + System.currentTimeMillis() + "}", 7, TimeUnit.DAYS);
        store.ok("Session", "SET token:" + token.substring(0, 8) + "...", userId, "登录成功，7天有效");
        return Map.of("token", token, "userId", userId, "ttl", "7天",
                "desc", "登录成功，Token 7天有效（活跃用户自动续期）");
    }

    /** 校验 Token */
    public Map<String, Object> sessionVerify(String token) {
        String key   = RedisKeys.SESSION_TOKEN + token;
        String value = redis.opsForValue().get(key);
        if (value != null) {
            // 活跃用户续期：每次访问重置 TTL
            redis.expire(key, 7, TimeUnit.DAYS);
        }
        boolean valid = value != null;
        store.ok("Session", "GET token:" + (token.length() > 8 ? token.substring(0, 8) : token) + "...", "验证Token", valid ? "有效" : "无效/已过期");
        return Map.of("valid", valid, "userInfo", value != null ? value : "{}",
                "desc", valid ? "Token 有效，用户信息已返回（TTL自动续期）" : "Token 无效或已过期，请重新登录");
    }

    /** 发送验证码（5分钟有效，同一号码60秒内只能发一次） */
    public Map<String, Object> sendCaptcha(String phone) {
        String limitKey = "captcha:limit:" + phone;
        // 检查60秒内是否已发过
        if (Boolean.TRUE.equals(redis.hasKey(limitKey))) {
            Long ttl = redis.getExpire(limitKey, TimeUnit.SECONDS);
            store.fail("Session", "发送验证码", phone, "发送频繁，" + ttl + "秒后再试");
            return Map.of("sent", false, "desc", "发送频繁！请 " + ttl + " 秒后再试");
        }
        String code = String.format("%06d", (int)(Math.random() * 1_000_000));
        String key  = RedisKeys.SESSION_CAPTCHA + phone;
        redis.opsForValue().set(key, code, 5, TimeUnit.MINUTES);    // 验证码5分钟有效
        redis.opsForValue().set(limitKey, "1", 60, TimeUnit.SECONDS); // 60秒内不能重发
        store.ok("Session", "SET captcha " + phone, "验证码", code + "（5分钟有效）");
        return Map.of("sent", true, "code", code, "desc", "验证码已发送（演示：" + code + "），5分钟内有效");
    }

    // ════════════════════════════════════════════════════════
    // 场景 13：延迟队列（ZSet 模拟）
    // score = 执行时间戳，消费者定时扫描到期的任务
    // ════════════════════════════════════════════════════════

    /** 添加延迟任务（N 秒后执行） */
    public Map<String, Object> delayQueueAdd(String taskId, String taskData, int delaySeconds) {
        String key        = RedisKeys.QUEUE_DELAY;
        double executeAt  = System.currentTimeMillis() + delaySeconds * 1000L;
        // ZSet：score = 执行时间戳，member = 任务内容
        redis.opsForZSet().add(key, taskId + ":" + taskData, executeAt);
        store.ok("延迟队列", "ZADD " + key, taskId, "将在" + delaySeconds + "s后执行，score=" + (long)executeAt);
        return Map.of("taskId", taskId, "delaySeconds", delaySeconds,
                "executeAt", new Date((long)executeAt).toString(),
                "desc", "延迟任务已入队，将在 " + delaySeconds + " 秒后执行");
    }

    /** 消费到期的延迟任务（定时任务调用此方法） */
    public Map<String, Object> delayQueuePoll() {
        String key  = RedisKeys.QUEUE_DELAY;
        long   now  = System.currentTimeMillis();
        // ZRANGEBYSCORE 查询 score <= now 的任务（已到执行时间）
        Set<String> tasks = redis.opsForZSet().rangeByScore(key, 0, now);
        if (tasks == null || tasks.isEmpty()) {
            return Map.of("tasks", List.of(), "desc", "暂无到期任务");
        }
        List<String> processed = new ArrayList<>();
        for (String task : tasks) {
            // 删除已消费的任务（防止重复消费）
            Long removed = redis.opsForZSet().remove(key, task);
            if (removed != null && removed > 0) {
                processed.add(task);
                log.info("[延迟队列] 执行到期任务: {}", task);
            }
        }
        store.ok("延迟队列", "ZPOPMIN " + key, "<=now", "消费" + processed.size() + "个任务");
        return Map.of("tasks", processed, "count", processed.size(),
                "desc", "消费到期任务 " + processed.size() + " 个：" + processed);
    }

    // ════════════════════════════════════════════════════════
    // 场景 14：购物车（Hash）
    // Hash 结构：key=cart:userId, field=productId, value=quantity
    // ════════════════════════════════════════════════════════

    /** 加入购物车 */
    public Map<String, Object> cartAdd(String userId, String productId, int qty) {
        String key = RedisKeys.CART_USER + userId;
        // HINCRBY：对 field 的值原子增加（支持增加数量）
        redis.opsForHash().increment(key, productId, qty);
        redis.expire(key, 30, TimeUnit.DAYS); // 购物车30天有效
        Long total = redis.opsForHash().size(key);
        store.ok("购物车", "HINCRBY " + key, productId + " qty+" + qty, "购物车共" + total + "种商品");
        return Map.of("userId", userId, "productId", productId, "qty", qty, "totalItems", total,
                "desc", "已加入购物车：" + productId + " x" + qty + "，购物车共 " + total + " 种商品");
    }

    /** 查看购物车 */
    public Map<String, Object> cartGet(String userId) {
        String key  = RedisKeys.CART_USER + userId;
        Map<Object, Object> cart = redis.opsForHash().entries(key);
        store.ok("购物车", "HGETALL " + key, userId, cart.size() + " 种商品");
        return Map.of("userId", userId, "cart", cart, "count", cart.size(),
                "desc", userId + " 的购物车，共 " + cart.size() + " 种商品");
    }

    /** 修改购物车商品数量 */
    public Map<String, Object> cartUpdate(String userId, String productId, int qty) {
        String key = RedisKeys.CART_USER + userId;
        if (qty <= 0) {
            redis.opsForHash().delete(key, productId);
            store.ok("购物车", "HDEL " + key, productId, "已删除");
            return Map.of("deleted", true, "desc", productId + " 已从购物车移除");
        }
        redis.opsForHash().put(key, productId, String.valueOf(qty));
        store.ok("购物车", "HSET " + key, productId + "=" + qty, "已更新");
        return Map.of("userId", userId, "productId", productId, "qty", qty, "desc", "数量已更新为 " + qty);
    }

    // ════════════════════════════════════════════════════════
    // 场景 15：数据持久化信息
    // 查询 RDB/AOF 配置和最近快照信息
    // ════════════════════════════════════════════════════════

    /** 获取 Redis 服务器信息（持久化状态、内存使用等） */
    public Map<String, Object> getServerInfo() {
        Properties info = redis.getConnectionFactory() != null
                ? redis.getConnectionFactory().getConnection().serverCommands().info()
                : new Properties();
        Map<String, Object> result = new LinkedHashMap<>();
        if (info != null) {
            result.put("redis_version",       info.getProperty("redis_version", "unknown"));
            result.put("used_memory_human",   info.getProperty("used_memory_human", "unknown"));
            result.put("connected_clients",   info.getProperty("connected_clients", "0"));
            result.put("rdb_last_save_time",  info.getProperty("rdb_last_save_time", "0"));
            result.put("rdb_changes_since_last_save", info.getProperty("rdb_changes_since_last_save", "0"));
            result.put("aof_enabled",         info.getProperty("aof_enabled", "0"));
            result.put("total_commands_processed", info.getProperty("total_commands_processed", "0"));
            result.put("keyspace_hits",       info.getProperty("keyspace_hits", "0"));
            result.put("keyspace_misses",     info.getProperty("keyspace_misses", "0"));
            result.put("uptime_in_seconds",   info.getProperty("uptime_in_seconds", "0"));
        }
        store.ok("持久化", "INFO", "server", "获取服务器信息");
        return Map.of("info", result, "desc", "Redis 服务器运行状态信息");
    }

    /** 手动触发 RDB 快照（BGSAVE，后台异步保存） */
    public Map<String, Object> triggerBgSave() {
        try {
            redis.getConnectionFactory().getConnection().serverCommands().bgSave();
            store.ok("持久化", "BGSAVE", "手动触发", "后台RDB快照已开始");
            return Map.of("triggered", true, "desc", "BGSAVE 已触发，Redis 将在后台异步生成 RDB 快照文件（dump.rdb）");
        } catch (Exception e) {
            store.fail("持久化", "BGSAVE", "手动触发", e.getMessage());
            return Map.of("triggered", false, "desc", "触发失败：" + e.getMessage());
        }
    }

    // ════════════════════════════════════════════════════════
    // 场景 16：缓存穿透、击穿、雪崩防护演示
    // ════════════════════════════════════════════════════════

    /**
     * 缓存穿透防护：空值缓存
     * 数据库中不存在的数据，也在缓存中存储空值，防止每次都穿透到 DB
     */
    public Map<String, Object> cacheNullProtect(String productId) {
        String key   = RedisKeys.CACHE_PRODUCT + productId;
        String value = redis.opsForValue().get(key);
        if (value != null) {
            boolean isNullCache = "NULL".equals(value);
            store.ok("缓存防护", "GET " + key, productId, isNullCache ? "空值缓存（防穿透）" : "命中缓存");
            return Map.of("hit", true, "isNullCache", isNullCache, "value", value,
                    "desc", isNullCache ? "空值缓存命中！拦截穿透，不查DB" : "缓存命中：" + value);
        }
        // 模拟查数据库
        boolean existsInDb = productId.startsWith("P"); // P开头存在，其他不存在
        if (existsInDb) {
            String dbData = "{\"id\":\"" + productId + "\",\"name\":\"商品" + productId + "\",\"price\":99}";
            redis.opsForValue().set(key, dbData, 300 + (long)(Math.random() * 60), TimeUnit.SECONDS);
            store.ok("缓存防护", "SET " + key, productId, "DB查到，写入缓存");
            return Map.of("hit", false, "isNullCache", false, "value", dbData, "desc", "缓存未命中，查DB成功，已回填缓存");
        } else {
            // 数据库也没有，写入空值缓存（短TTL，防止缓存穿透攻击）
            redis.opsForValue().set(key, "NULL", 60, TimeUnit.SECONDS);
            store.ok("缓存防护", "SET NULL " + key, productId, "DB无此数据，写入空值缓存60s");
            return Map.of("hit", false, "isNullCache", true, "value", "NULL",
                    "desc", "DB无此商品，写入空值缓存（60s），防止反复穿透DB");
        }
    }

    // ── 操作日志相关 ──────────────────────────────────────

    public List<RedisResultStore.OpLog> getLogs() { return store.getAll(); }
    public Map<String, Long> getSummary()         { return store.getSummary(); }
    public void clearLogs()                        { store.clear(); }
}