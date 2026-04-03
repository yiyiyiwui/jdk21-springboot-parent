package com.springbootredis.controller;

import com.springbootredis.service.RedisSceneService;
import com.springbootredis.util.RedisResultStore;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Redis 场景演示 Controller
 *
 * 涵盖 16 种 Redis 核心使用场景：
 *  1.  缓存（Cache-Aside 模式）
 *  2.  计数器（INCR 原子自增）
 *  3.  分布式锁（SET NX + Lua 释放）
 *  4.  限流（固定窗口 + 滑动窗口）
 *  5.  排行榜（ZSet）
 *  6.  签到与位图（Bitmap）
 *  7.  布隆过滤器（防缓存穿透）
 *  8.  地理位置（GEO 附近搜索）
 *  9.  发布订阅（Pub/Sub）
 *  10. Lua 脚本原子操作
 *  11. 分布式唯一 ID
 *  12. Session / Token / 验证码
 *  13. 延迟队列（ZSet 模拟）
 *  14. 购物车（Hash）
 *  15. 数据持久化信息
 *  16. 缓存穿透/击穿/雪崩防护
 */
@Tag(name = "Redis 场景演示")
@RestController
@RequestMapping("/redis")
@RequiredArgsConstructor
@Slf4j
public class RedisController {

    private final RedisSceneService svc;

    // ─────────────────────────────────────────────────────────
    // 公共：操作日志面板
    // ─────────────────────────────────────────────────────────

    @GetMapping("/logs")
    @Operation(summary = "获取所有操作日志（前端轮询）")
    public List<RedisResultStore.OpLog> getLogs() { return svc.getLogs(); }

    @GetMapping("/summary")
    @Operation(summary = "各场景操作统计")
    public Map<String, Long> getSummary() { return svc.getSummary(); }

    @DeleteMapping("/logs")
    @Operation(summary = "清空操作日志")
    public Map<String, String> clearLogs() { svc.clearLogs(); return Map.of("msg", "已清空"); }

    // ─────────────────────────────────────────────────────────
    // 场景 1：缓存（Cache-Aside）
    // ─────────────────────────────────────────────────────────

    @PostMapping("/cache/set")
    @Operation(summary = "缓存 - 写入（随机TTL防雪崩）")
    public Map<String, Object> cacheSet(@RequestBody Map<String, String> body) {
        return svc.cacheSet(
                body.getOrDefault("userId", "U001"),
                body.getOrDefault("data", "{\"name\":\"张三\",\"age\":25}")
        );
    }

    @GetMapping("/cache/get/{userId}")
    @Operation(summary = "缓存 - 读取（Cache-Aside）")
    public Map<String, Object> cacheGet(@PathVariable String userId) {
        return svc.cacheGet(userId);
    }

    @DeleteMapping("/cache/del/{userId}")
    @Operation(summary = "缓存 - 删除（数据更新后主动删缓存）")
    public Map<String, Object> cacheDel(@PathVariable String userId) {
        return svc.cacheDel(userId);
    }

    // ─────────────────────────────────────────────────────────
    // 场景 2：计数器
    // ─────────────────────────────────────────────────────────

    @PostMapping("/counter/view/{articleId}")
    @Operation(summary = "计数器 - 文章阅读数+1")
    public Map<String, Object> incrView(@PathVariable String articleId) {
        return svc.incrView(articleId);
    }

    @GetMapping("/counter/views")
    @Operation(summary = "计数器 - 批量查询文章阅读数")
    public Map<String, Object> batchViews(@RequestParam List<String> ids) {
        return svc.batchGetViews(ids);
    }

    @PostMapping("/counter/pv")
    @Operation(summary = "计数器 - 网站 PV +1")
    public Map<String, Object> incrPv() {
        return svc.incrPv();
    }

    // ─────────────────────────────────────────────────────────
    // 场景 3：分布式锁
    // ─────────────────────────────────────────────────────────

    @PostMapping("/lock/acquire")
    @Operation(summary = "分布式锁 - 加锁（防重复支付）")
    public Map<String, Object> acquireLock(@RequestBody Map<String, String> body) {
        return svc.acquirePayLock(body.getOrDefault("orderId", "ORD001"));
    }

    @PostMapping("/lock/release")
    @Operation(summary = "分布式锁 - 释放锁")
    public Map<String, Object> releaseLock(@RequestBody Map<String, String> body) {
        return svc.releasePayLock(
                body.getOrDefault("orderId", "ORD001"),
                body.getOrDefault("token", "")
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 4：限流
    // ─────────────────────────────────────────────────────────

    @PostMapping("/ratelimit/fixed")
    @Operation(summary = "限流 - 固定窗口（1分钟10次）")
    public Map<String, Object> rateLimitFixed(@RequestBody Map<String, String> body) {
        return svc.rateLimitFixed(
                body.getOrDefault("userId", "U001"),
                body.getOrDefault("api", "/api/order")
        );
    }

    @PostMapping("/ratelimit/sliding")
    @Operation(summary = "限流 - 滑动窗口（60秒5次，更精确）")
    public Map<String, Object> rateLimitSliding(@RequestBody Map<String, String> body) {
        return svc.rateLimitSliding(body.getOrDefault("userId", "U001"));
    }

    // ─────────────────────────────────────────────────────────
    // 场景 5：排行榜
    // ─────────────────────────────────────────────────────────

    @PostMapping("/rank/score")
    @Operation(summary = "排行榜 - 更新玩家分数")
    public Map<String, Object> rankAddScore(@RequestBody Map<String, Object> body) {
        return svc.rankAddScore(
                (String) body.getOrDefault("player", "玩家A"),
                Double.parseDouble(body.getOrDefault("score", 100).toString())
        );
    }

    @GetMapping("/rank/top/{n}")
    @Operation(summary = "排行榜 - 获取 Top N")
    public Map<String, Object> rankTopN(@PathVariable int n) {
        return svc.rankTopN(Math.min(n, 100));
    }

    @GetMapping("/rank/player/{name}")
    @Operation(summary = "排行榜 - 查询玩家排名")
    public Map<String, Object> rankPlayer(@PathVariable String name) {
        return svc.rankGetPlayer(name);
    }

    // ─────────────────────────────────────────────────────────
    // 场景 6：签到与位图
    // ─────────────────────────────────────────────────────────

    @PostMapping("/checkin/{userId}")
    @Operation(summary = "签到 - 用户签到（今天）")
    public Map<String, Object> checkIn(@PathVariable String userId) {
        return svc.checkIn(userId);
    }

    @GetMapping("/checkin/record/{userId}")
    @Operation(summary = "签到 - 查询本月签到记录")
    public Map<String, Object> checkInRecord(@PathVariable String userId) {
        return svc.getCheckInRecord(userId);
    }

    @PostMapping("/checkin/active/{userId}")
    @Operation(summary = "签到 - 标记今日活跃用户（Bitmap）")
    public Map<String, Object> markActive(@PathVariable String userId) {
        return svc.markActiveUser(userId);
    }

    // ─────────────────────────────────────────────────────────
    // 场景 7：布隆过滤器
    // ─────────────────────────────────────────────────────────

    @PostMapping("/bloom/email/check")
    @Operation(summary = "布隆过滤器 - 邮箱注册检查")
    public Map<String, Object> bloomCheckEmail(@RequestBody Map<String, String> body) {
        return svc.bloomCheckEmail(body.getOrDefault("email", "test@example.com"));
    }

    @PostMapping("/bloom/email/add")
    @Operation(summary = "布隆过滤器 - 注册成功写入邮箱")
    public Map<String, Object> bloomAddEmail(@RequestBody Map<String, String> body) {
        return svc.bloomAddEmail(body.getOrDefault("email", "test@example.com"));
    }

    @GetMapping("/bloom/product/{productId}")
    @Operation(summary = "布隆过滤器 - 商品ID防缓存穿透")
    public Map<String, Object> bloomProduct(@PathVariable String productId) {
        return svc.bloomCheckProduct(productId);
    }

    // ─────────────────────────────────────────────────────────
    // 场景 8：地理位置
    // ─────────────────────────────────────────────────────────

    @PostMapping("/geo/driver/update")
    @Operation(summary = "地理位置 - 更新骑手位置")
    public Map<String, Object> geoUpdate(@RequestBody Map<String, Object> body) {
        return svc.geoUpdateDriver(
                (String) body.getOrDefault("driverId", "D001"),
                Double.parseDouble(body.getOrDefault("lng", 116.397).toString()),
                Double.parseDouble(body.getOrDefault("lat", 39.916).toString())
        );
    }

    @PostMapping("/geo/driver/nearby")
    @Operation(summary = "地理位置 - 查询附近骑手")
    public Map<String, Object> geoNearby(@RequestBody Map<String, Object> body) {
        return svc.geoNearbyDrivers(
                Double.parseDouble(body.getOrDefault("lng", 116.397).toString()),
                Double.parseDouble(body.getOrDefault("lat", 39.916).toString()),
                Double.parseDouble(body.getOrDefault("radius", 5.0).toString())
        );
    }

    @GetMapping("/geo/distance")
    @Operation(summary = "地理位置 - 计算两点距离")
    public Map<String, Object> geoDistance(
            @RequestParam String member1, @RequestParam String member2) {
        return svc.geoDistance(member1, member2);
    }

    // ─────────────────────────────────────────────────────────
    // 场景 9：发布订阅
    // ─────────────────────────────────────────────────────────

    @PostMapping("/pubsub/publish")
    @Operation(summary = "发布订阅 - 发布消息")
    public Map<String, Object> publish(@RequestBody Map<String, String> body) {
        return svc.publish(
                body.getOrDefault("channel", "channel:system:notify"),
                body.getOrDefault("message", "系统通知：服务已重启")
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 10：Lua 脚本原子操作
    // ─────────────────────────────────────────────────────────

    @PostMapping("/lua/stock/init")
    @Operation(summary = "Lua - 初始化商品库存")
    public Map<String, Object> luaInitStock(@RequestBody Map<String, Object> body) {
        return svc.luaInitStock(
                (String) body.getOrDefault("itemId", "ITEM-001"),
                (int) body.getOrDefault("stock", 10)
        );
    }

    @PostMapping("/lua/stock/deduct/{itemId}")
    @Operation(summary = "Lua - 原子扣减库存（防超卖）")
    public Map<String, Object> luaDeductStock(@PathVariable String itemId) {
        return svc.luaDeductStock(itemId);
    }

    @PostMapping("/lua/points/exchange")
    @Operation(summary = "Lua - 原子积分兑换")
    public Map<String, Object> luaExchange(@RequestBody Map<String, Object> body) {
        return svc.luaExchangePoints(
                (String) body.getOrDefault("userId", "U001"),
                (int)    body.getOrDefault("cost", 30)
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 11：分布式唯一 ID
    // ─────────────────────────────────────────────────────────

    @PostMapping("/uid/order")
    @Operation(summary = "分布式唯一ID - 生成订单号")
    public Map<String, Object> generateOrderId() {
        return svc.generateOrderId();
    }

    @PostMapping("/uid/biz/{bizType}")
    @Operation(summary = "分布式唯一ID - 生成业务ID")
    public Map<String, Object> generateBizId(@PathVariable String bizType) {
        return svc.generateBizId(bizType);
    }

    // ─────────────────────────────────────────────────────────
    // 场景 12：Session / Token / 验证码
    // ─────────────────────────────────────────────────────────

    @PostMapping("/session/login")
    @Operation(summary = "Session - 登录生成 Token")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        return svc.sessionLogin(body.getOrDefault("userId", "U001"));
    }

    @GetMapping("/session/verify/{token}")
    @Operation(summary = "Session - 校验 Token（自动续期）")
    public Map<String, Object> verify(@PathVariable String token) {
        return svc.sessionVerify(token);
    }

    @PostMapping("/session/captcha")
    @Operation(summary = "Session - 发送验证码（限频）")
    public Map<String, Object> captcha(@RequestBody Map<String, String> body) {
        return svc.sendCaptcha(body.getOrDefault("phone", "13800138000"));
    }

    // ─────────────────────────────────────────────────────────
    // 场景 13：延迟队列
    // ─────────────────────────────────────────────────────────

    @PostMapping("/delay/add")
    @Operation(summary = "延迟队列 - 添加延迟任务")
    public Map<String, Object> delayAdd(@RequestBody Map<String, Object> body) {
        return svc.delayQueueAdd(
                (String) body.getOrDefault("taskId", "TASK-" + System.currentTimeMillis()),
                (String) body.getOrDefault("data",   "订单超时取消"),
                (int)    body.getOrDefault("delaySeconds", 10)
        );
    }

    @PostMapping("/delay/poll")
    @Operation(summary = "延迟队列 - 消费到期任务")
    public Map<String, Object> delayPoll() {
        return svc.delayQueuePoll();
    }

    // ─────────────────────────────────────────────────────────
    // 场景 14：购物车
    // ─────────────────────────────────────────────────────────

    @PostMapping("/cart/add")
    @Operation(summary = "购物车 - 加入商品")
    public Map<String, Object> cartAdd(@RequestBody Map<String, Object> body) {
        return svc.cartAdd(
                (String) body.getOrDefault("userId",    "U001"),
                (String) body.getOrDefault("productId", "P001"),
                (int)    body.getOrDefault("qty",       1)
        );
    }

    @GetMapping("/cart/{userId}")
    @Operation(summary = "购物车 - 查看购物车")
    public Map<String, Object> cartGet(@PathVariable String userId) {
        return svc.cartGet(userId);
    }

    @PutMapping("/cart/update")
    @Operation(summary = "购物车 - 修改商品数量（qty=0则删除）")
    public Map<String, Object> cartUpdate(@RequestBody Map<String, Object> body) {
        return svc.cartUpdate(
                (String) body.getOrDefault("userId",    "U001"),
                (String) body.getOrDefault("productId", "P001"),
                (int)    body.getOrDefault("qty",       1)
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 15：数据持久化
    // ─────────────────────────────────────────────────────────

    @GetMapping("/persist/info")
    @Operation(summary = "持久化 - 查询服务器状态信息")
    public Map<String, Object> serverInfo() {
        return svc.getServerInfo();
    }

    @PostMapping("/persist/bgsave")
    @Operation(summary = "持久化 - 手动触发 RDB 快照")
    public Map<String, Object> bgSave() {
        return svc.triggerBgSave();
    }

    // ─────────────────────────────────────────────────────────
    // 场景 16：缓存穿透/击穿/雪崩防护
    // ─────────────────────────────────────────────────────────

    @GetMapping("/cache/product/{productId}")
    @Operation(summary = "缓存防护 - 防穿透（空值缓存）演示")
    public Map<String, Object> cacheProduct(@PathVariable String productId) {
        return svc.cacheNullProtect(productId);
    }
}