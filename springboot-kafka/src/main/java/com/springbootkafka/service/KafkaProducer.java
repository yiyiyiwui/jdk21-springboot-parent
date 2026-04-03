package com.springbootkafka.service;

import com.springbootkafka.config.KafkaTopics;
import com.springbootkafka.util.KafkaMessageStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Kafka 生产者 Service
 * 封装各种场景的消息发送逻辑
 */
@Service
@Slf4j
public class KafkaProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final KafkaTemplate<String, String> txKafkaTemplate;
    private final KafkaMessageStore store;

    public KafkaProducer(
            @Qualifier("kafkaTemplate") KafkaTemplate<String, String> kafkaTemplate,
            @Qualifier("transactionalKafkaTemplate") KafkaTemplate<String, String> txKafkaTemplate,
            KafkaMessageStore store) {
        this.kafkaTemplate   = kafkaTemplate;
        this.txKafkaTemplate = txKafkaTemplate;
        this.store           = store;
    }

    // ════════════════════════════════════════════════════════
    // 1. 点对点消息（一对一）
    //    一个生产者 → 一个消费者组内的某一个消费者
    // ════════════════════════════════════════════════════════
    public void sendPointToPoint(String message) {
        // 不指定 key 时，Kafka 会轮询分区；同一 key 的消息始终路由到同一分区
        kafkaTemplate.send(KafkaTopics.POINT_TO_POINT, message);
        store.addProduce(KafkaTopics.POINT_TO_POINT, message, "点对点");
        log.info("[点对点] 发送消息: {}", message);
    }

    // ════════════════════════════════════════════════════════
    // 2. 广播消息（一对多）
    //    不同消费者组各自都有一份完整消息副本
    // ════════════════════════════════════════════════════════
    public void sendBroadcast(String message) {
        kafkaTemplate.send(KafkaTopics.BROADCAST, message);
        store.addProduce(KafkaTopics.BROADCAST, message, "广播");
        log.info("[广播] 发送消息: {}", message);
    }

    // ════════════════════════════════════════════════════════
    // 3. 应用解耦
    //    下单后发布订单事件，库存服务和通知服务各自订阅，互不干扰
    // ════════════════════════════════════════════════════════
    public void sendOrderEvent(String orderId, String product, int qty) {
        // 使用 JSON 格式封装业务事件，消费者可按需解析
        String payload = """
                {"orderId":"%s","product":"%s","qty":%d,"ts":%d}
                """.formatted(orderId, product, qty, System.currentTimeMillis()).strip();
        kafkaTemplate.send(KafkaTopics.ORDER_EVENT, orderId, payload);
        store.addProduce(KafkaTopics.ORDER_EVENT, payload, "订单事件");
        log.info("[解耦] 订单事件发布: {}", payload);
    }

    // ════════════════════════════════════════════════════════
    // 4. 异步处理
    //    接口立即返回，邮件任务交给 Kafka 异步处理，不阻塞主流程
    // ════════════════════════════════════════════════════════
    public void sendEmailTask(String to, String subject) {
        String payload = """
                {"to":"%s","subject":"%s","taskId":"%s"}
                """.formatted(to, subject, UUID.randomUUID().toString().substring(0, 8)).strip();
        kafkaTemplate.send(KafkaTopics.EMAIL_TASK, payload);
        store.addProduce(KafkaTopics.EMAIL_TASK, payload, "异步邮件");
        log.info("[异步] 邮件任务入队: {}", payload);
    }

    // ════════════════════════════════════════════════════════
    // 5. 流量削峰
    //    批量请求先写入 Kafka，消费者按自身处理能力逐条消费
    // ════════════════════════════════════════════════════════
    public int sendSeckillBurst(String itemId, int count) {
        // 模拟 count 条并发请求同时到达，全部写入 Kafka，不直接打到 DB
        for (int i = 1; i <= count; i++) {
            String payload = """
                    {"itemId":"%s","userId":"user_%d","reqNo":"%s"}
                    """.formatted(itemId, i, UUID.randomUUID().toString().substring(0, 6)).strip();
            kafkaTemplate.send(KafkaTopics.SECKILL_REQUEST, itemId, payload);
            store.addProduce(KafkaTopics.SECKILL_REQUEST, payload, "削峰 " + i + "/" + count);
        }
        log.info("[削峰] 秒杀请求批量入队，共 {} 条", count);
        return count;
    }

    // ════════════════════════════════════════════════════════
    // 6. 并发处理（多分区并行）
    //    发送到 3 分区 Topic，3 个消费者实例可并行消费，提升吞吐
    // ════════════════════════════════════════════════════════
    public void sendConcurrentLog(String logContent, int partitionKey) {
        // 用 partitionKey 字符串做 key，Kafka 按 key.hashCode % partitions 决定分区
        // 相同 key 的消息保证顺序，不同 key 可路由到不同分区实现并发
        String key = "partition-" + (Math.abs(partitionKey) % 3);
        kafkaTemplate.send(KafkaTopics.CONCURRENT_LOG, key, logContent);
        store.addProduce(KafkaTopics.CONCURRENT_LOG, logContent, "分区" + (Math.abs(partitionKey) % 3));
        log.info("[并发] 日志发送到 key={}: {}", key, logContent);
    }

    // ════════════════════════════════════════════════════════
    // 7. 数据同步（模拟 CDC）
    //    数据库记录变更后发布事件，下游服务订阅并同步数据
    // ════════════════════════════════════════════════════════
    public void sendDbSyncEvent(String table, String op, String record) {
        // op: INSERT / UPDATE / DELETE，模拟 Binlog/CDC 事件
        String payload = """
                {"table":"%s","op":"%s","data":%s,"ts":%d}
                """.formatted(table, op, record, System.currentTimeMillis()).strip();
        kafkaTemplate.send(KafkaTopics.DB_SYNC, table, payload);
        store.addProduce(KafkaTopics.DB_SYNC, payload, "数据同步 " + op);
        log.info("[数据同步] {} {} → {}", table, op, record);
    }

    // ════════════════════════════════════════════════════════
    // 8. 用户行为追踪
    //    记录用户操作埋点，用于后续数据分析
    // ════════════════════════════════════════════════════════
    public void trackUserAction(String userId, String action, String page) {
        String payload = """
                {"userId":"%s","action":"%s","page":"%s","ts":%d,"sessionId":"%s"}
                """.formatted(userId, action, page, System.currentTimeMillis(),
                UUID.randomUUID().toString().substring(0, 8)).strip();
        // 用 userId 做 key，同一用户的行为保证顺序，便于后续分析用户路径
        kafkaTemplate.send(KafkaTopics.USER_TRACK, userId, payload);
        store.addProduce(KafkaTopics.USER_TRACK, payload, "用户追踪");
        log.info("[追踪] 用户行为记录: {}", payload);
    }

    // ════════════════════════════════════════════════════════
    // 9. 死信队列
    //    发送一条"会消费失败"的消息，触发死信转移逻辑
    // ════════════════════════════════════════════════════════
    public void sendToDlqDemo(String message, boolean shouldFail) {
        // shouldFail=true 时消息内容包含特殊标记，消费者检测到后模拟异常
        String payload = shouldFail ? "FAIL::" + message : message;
        kafkaTemplate.send(KafkaTopics.DLQ_NORMAL, payload);
        store.addProduce(KafkaTopics.DLQ_NORMAL, payload, shouldFail ? "预计失败→死信" : "正常消息");
        log.info("[死信] 发送消息（shouldFail={}）: {}", shouldFail, payload);
    }

    // ════════════════════════════════════════════════════════
    // 10. 延迟消息（模拟）
    //     消息携带"期望消费时间"，消费者检测未到期则重新入队或等待
    //     真实场景建议用 RocketMQ 或 Redisson DelayQueue；
    //     此处用 ScheduledExecutor 模拟延迟投递效果，便于演示
    // ════════════════════════════════════════════════════════
    public void sendDelayMessage(String message, int delaySeconds) {
        long executeAt = Instant.now().plusSeconds(delaySeconds).toEpochMilli();
        String payload = """
                {"message":"%s","executeAt":%d,"delaySeconds":%d}
                """.formatted(message, executeAt, delaySeconds).strip();

        // 使用虚拟线程（JDK21 特性）延迟投递，模拟延迟队列效果
        Thread.ofVirtual().name("delay-sender").start(() -> {
            try {
                TimeUnit.SECONDS.sleep(delaySeconds);
                kafkaTemplate.send(KafkaTopics.DELAY_MESSAGE, payload);
                store.addProduce(KafkaTopics.DELAY_MESSAGE, payload, "延迟" + delaySeconds + "s后到达");
                log.info("[延迟] {}s 后消息投递: {}", delaySeconds, payload);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                // 捕获应用关闭等异常，避免虚拟线程报错刷屏
                log.warn("[延迟] 消息投递异常（可能是应用关闭）: {}", e.getMessage());
            }
        });

        // 立即在日志中记录"已提交延迟任务"的状态，供前端感知
        store.addProduce(KafkaTopics.DELAY_MESSAGE,
                "【已提交】将在 " + delaySeconds + "s 后发送: " + message, "延迟调度");
        log.info("[延迟] 已提交延迟 {}s 任务: {}", delaySeconds, message);
    }

    // ════════════════════════════════════════════════════════
    // 11. 消息回溯
    //     先发送若干历史消息，前端可触发 Offset 重置后重新消费
    // ════════════════════════════════════════════════════════
    public int sendReplayMessages(int count) {
        for (int i = 1; i <= count; i++) {
            String payload = "历史消息 #" + i + " [" + System.currentTimeMillis() + "]";
            kafkaTemplate.send(KafkaTopics.REPLAY_TOPIC, payload);
            store.addProduce(KafkaTopics.REPLAY_TOPIC, payload, "可回溯");
        }
        log.info("[回溯] 已发送 {} 条历史消息到回溯 Topic", count);
        return count;
    }

    // ════════════════════════════════════════════════════════
    // 12. 事务消息
    //     在同一 Kafka 事务中发送多条消息，要么全部成功，要么全部回滚
    //     确保"恰好一次"（Exactly Once）语义
    // ════════════════════════════════════════════════════════
    @Transactional("kafkaTransactionManager")
    public void sendTransactional(List<String> messages, boolean rollback) {
        log.info("[事务] 开启 Kafka 事务，共 {} 条消息", messages.size());
        for (int i = 0; i < messages.size(); i++) {
            String payload = messages.get(i);
            txKafkaTemplate.send(KafkaTopics.TRANSACTION_TOPIC, payload);
            store.addProduce(KafkaTopics.TRANSACTION_TOPIC, payload, "事务中 " + (i + 1) + "/" + messages.size());
            log.info("[事务] 发送第 {} 条: {}", i + 1, payload);
        }

        if (rollback) {
            // 抛出异常触发事务回滚，所有消息不会提交到 Kafka
            log.warn("[事务] 主动触发回滚！");
            throw new RuntimeException("事务回滚演示：所有消息已撤回");
        }
        log.info("[事务] 事务提交成功，所有消息已写入 Kafka");
    }
}