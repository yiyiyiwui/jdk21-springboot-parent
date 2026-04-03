package com.springbootkafka.util;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Kafka 消息日志工具类（内存存储，演示用）
 * 
 * 前端通过轮询接口查看生产者发出的消息和消费者接收的消息，
 * 此类充当"消息面板"的数据源。
 * 生产环境应替换为数据库或 Redis。
 */
@Component
public class KafkaMessageStore {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    /**
     * 消息记录 DTO
     */
    @Data
    public static class MsgRecord {
        /** 唯一ID，用于前端列表 key */
        private long   id;
        /** 所属 Topic */
        private String topic;
        /** 消息内容 */
        private String payload;
        /** 发生时间 */
        private String time;
        /** 方向：PRODUCE（生产） / CONSUME（消费） */
        private String direction;
        /** 额外标签，如 "分区0" "死信" "延迟5s" 等 */
        private String tag;

        public MsgRecord(long id, String topic, String payload,
                         String direction, String tag) {
            this.id        = id;
            this.topic     = topic;
            this.payload   = payload;
            this.direction = direction;
            this.tag       = tag;
            this.time      = LocalDateTime.now().format(FMT);
        }
    }

    /** 全局自增 ID */
    private static long SEQ = 0;

    /** 按 topic 分组存储消息，最多保留最新 200 条 */
    private final Map<String, CopyOnWriteArrayList<MsgRecord>> store = new ConcurrentHashMap<>();

    /**
     * 记录一条生产消息
     *
     * @param topic   Topic 名
     * @param payload 消息内容
     * @param tag     标签（可为空）
     */
    public synchronized void addProduce(String topic, String payload, String tag) {
        add(topic, payload, "PRODUCE", tag);
    }

    /**
     * 记录一条消费消息
     *
     * @param topic   Topic 名
     * @param payload 消息内容
     * @param tag     标签（可为空）
     */
    public synchronized void addConsume(String topic, String payload, String tag) {
        add(topic, payload, "CONSUME", tag);
    }

    private void add(String topic, String payload, String direction, String tag) {
        var list = store.computeIfAbsent(topic, k -> new CopyOnWriteArrayList<>());
        list.add(0, new MsgRecord(++SEQ, topic, payload, direction, tag));
        // 只保留最近 200 条，防止内存无限增长
        if (list.size() > 200) {
            list.subList(200, list.size()).clear();
        }
    }

    /**
     * 查询某个 Topic 下的消息列表
     */
    public List<MsgRecord> getByTopic(String topic) {
        return store.getOrDefault(topic, new CopyOnWriteArrayList<>());
    }

    /**
     * 查询所有消息（按 ID 倒序，最新在前）
     */
    public List<MsgRecord> getAll() {
        return store.values().stream()
                .flatMap(List::stream)
                .sorted((a, b) -> Long.compare(b.getId(), a.getId()))
                .toList();
    }

    /**
     * 清空所有消息记录
     */
    public void clear() {
        store.clear();
    }
}