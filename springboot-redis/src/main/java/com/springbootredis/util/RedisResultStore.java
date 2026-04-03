package com.springbootredis.util;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Redis 操作日志存储（内存，演示用）
 *
 * 前端通过轮询 /redis/logs 接口查看每次 Redis 操作的输入输出，
 * 直观感受各场景效果。生产环境无需此类。
 */
@Component
public class RedisResultStore {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static long SEQ = 0;

    /**
     * 操作日志记录
     */
    @Data
    public static class OpLog {
        private long   id;
        private String scene;      // 所属场景，如 "缓存" "排行榜"
        private String operation;  // 操作描述，如 "SET user:1001"
        private String input;      // 请求参数
        private String output;     // Redis 返回结果
        private String time;
        private boolean success;

        public OpLog(long id, String scene, String operation,
                     String input, String output, boolean success) {
            this.id        = id;
            this.scene     = scene;
            this.operation = operation;
            this.input     = input;
            this.output    = output;
            this.success   = success;
            this.time      = LocalDateTime.now().format(FMT);
        }
    }

    private final CopyOnWriteArrayList<OpLog> logs = new CopyOnWriteArrayList<>();

    public synchronized void log(String scene, String operation, String input, String output, boolean success) {
        logs.addFirst(new OpLog(++SEQ, scene, operation, input, output, success));
        // 最多保留 500 条
        if (logs.size() > 500) logs.subList(500, logs.size()).clear();
    }

    public void ok(String scene, String operation, String input, Object output) {
        log(scene, operation, input, String.valueOf(output), true);
    }

    public void fail(String scene, String operation, String input, String reason) {
        log(scene, operation, input, "❌ " + reason, false);
    }

    public List<OpLog> getAll() {
        return List.copyOf(logs);
    }

    public List<OpLog> getByScene(String scene) {
        return logs.stream().filter(l -> l.getScene().equals(scene)).toList();
    }

    public void clear() { logs.clear(); }

    /** 各场景操作计数摘要（用于前端统计卡片） */
    public Map<String, Long> getSummary() {
        Map<String, Long> map = new ConcurrentHashMap<>();
        logs.forEach(l -> map.merge(l.getScene(), 1L, Long::sum));
        return map;
    }
}