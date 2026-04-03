//package com.springbootredis.bak;
//
//import com.springbootcommon.util.Result;
//import com.springbootredis.service.RedisService;
//import io.swagger.v3.oas.annotations.Operation;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import lombok.RequiredArgsConstructor;
//import org.springframework.web.bind.annotation.*;
//
//import java.time.Duration;
//import java.util.List;
//import java.util.Map;
//import java.util.Set;
//import java.util.UUID;
//
///**
// * Redis Controller - JDK21 使用 springdoc @Operation/@Tag 注解
// */
//@Tag(name = "Redis 演示")
//@RestController
//@RequestMapping("/redis")
//@RequiredArgsConstructor
//public class RedisController {
//
//    private final RedisService redisService;
//
//    @Operation(summary = "String - 设置值")
//    @PostMapping("/string/set")
//    public Result<String> stringSet(@RequestParam String key,
//                                    @RequestParam String value,
//                                    @RequestParam(defaultValue = "300") long seconds) {
//        redisService.set(key, value, Duration.ofSeconds(seconds));
//        return Result.success("设置成功");
//    }
//
//    @Operation(summary = "String - 获取值")
//    @GetMapping("/string/get")
//    public Result<Object> stringGet(@RequestParam String key) {
//        return Result.success(redisService.get(key).orElse(null));
//    }
//
//    @Operation(summary = "String - 计数器")
//    @PostMapping("/string/incr")
//    public Result<Long> stringIncr(@RequestParam String key,
//                                   @RequestParam(defaultValue = "1") long delta) {
//        return Result.success(redisService.increment(key, delta));
//    }
//
//    @Operation(summary = "Hash - 演示")
//    @PostMapping("/hash/demo")
//    public Result<Map<Object, Object>> hashDemo() {
//        String key = "user:hash:jdk21:1001";
//        // JDK21: Map.of() 不可变集合字面量更简洁
//        Map<String, Object> userMap = Map.of(
//                "name", "李四",
//                "age", 28,
//                "email", "lisi@example.com",
//                "lang", "Java21"
//        );
//        redisService.hSetAll(key, userMap);
//        redisService.set(key + ":ttl", "exists", Duration.ofMinutes(5));
//        return Result.success(redisService.hGetAll(key));
//    }
//
//    @Operation(summary = "List - 消息队列演示")
//    @PostMapping("/list/demo")
//    public Result<List<Object>> listDemo() {
//        String key = "msg:queue:jdk21";
//        List.of("虚拟线程消息1", "Record消息2", "SealedClass消息3")
//                .forEach(msg -> redisService.rPush(key, msg));
//        return Result.success(redisService.lRange(key, 0, -1));
//    }
//
//    @Operation(summary = "Set - 演示")
//    @PostMapping("/set/demo")
//    public Result<Set<Object>> setDemo() {
//        String key = "tags:set:jdk21";
//        redisService.sAdd(key, "Java21", "VirtualThread", "Records", "SealedClass", "PatternMatching");
//        return Result.success(redisService.sMembers(key));
//    }
//
//    @Operation(summary = "ZSet - 排行榜")
//    @PostMapping("/zset/leaderboard")
//    public Result<Set<Object>> leaderboard() {
//        String key = "game:leaderboard:jdk21";
//        Map.of("Alice", 9800.0, "Bob", 8500.0, "Charlie", 9200.0, "David", 7800.0, "Eve", 9500.0)
//                .forEach((player, score) -> redisService.zAdd(key, player, score));
//        return Result.success(redisService.zReverseRange(key, 0, 4));
//    }
//
//    @Operation(summary = "分布式锁演示")
//    @PostMapping("/lock/demo")
//    public Result<String> lockDemo() {
//        String lockKey = "distributed:lock:jdk21:order";
//        String requestId = UUID.randomUUID().toString();
//
//        if (!redisService.tryLock(lockKey, requestId, Duration.ofSeconds(30))) {
//            return Result.error(429, "获取锁失败，请稍后重试");
//        }
//        try {
//            Thread.sleep(100); // 模拟业务
//            return Result.success("业务完成，requestId=" + requestId);
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//            return Result.error("处理被中断");
//        } finally {
//            redisService.releaseLock(lockKey, requestId);
//        }
//    }
//
//    @Operation(summary = "删除Key")
//    @DeleteMapping("/delete")
//    public Result<String> delete(@RequestParam String key) {
//        redisService.delete(key);
//        return Result.success("删除成功");
//    }
//}