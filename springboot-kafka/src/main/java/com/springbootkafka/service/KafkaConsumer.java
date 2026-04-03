package com.springbootkafka.service;

import com.springbootkafka.config.KafkaTopics;
import com.springbootkafka.util.KafkaMessageStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Kafka 消费者 Service
 * 每个 @KafkaListener 方法对应一种消费场景
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumer {

    private final KafkaMessageStore store;
    private final KafkaTemplate<String, String> kafkaTemplate;

    // ════════════════════════════════════════════════════════
    // 1. 点对点消费
    //    同一消费者组（group-p2p）内只有一个实例会收到消息
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.POINT_TO_POINT, groupId = "group-p2p")
    public void consumePointToPoint(String message) {
        log.info("[点对点] 消费消息: {}", message);
        store.addConsume(KafkaTopics.POINT_TO_POINT, message, "已消费");
    }

    // ════════════════════════════════════════════════════════
    // 2. 广播消费 - 消费者组 A
    //    广播场景：两个不同消费者组都订阅同一 Topic，
    //    各自独立消费，相互不影响
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.BROADCAST, groupId = "group-broadcast-A")
    public void consumeBroadcastA(String message) {
        log.info("[广播-A] 消费组A收到: {}", message);
        store.addConsume(KafkaTopics.BROADCAST, "[消费者组A] " + message, "广播-组A");
    }

    /** 广播消费 - 消费者组 B（与 A 独立，各自都拿到完整消息） */
    @KafkaListener(topics = KafkaTopics.BROADCAST, groupId = "group-broadcast-B")
    public void consumeBroadcastB(String message) {
        log.info("[广播-B] 消费组B收到: {}", message);
        store.addConsume(KafkaTopics.BROADCAST, "[消费者组B] " + message, "广播-组B");
    }

    // ════════════════════════════════════════════════════════
    // 3. 应用解耦 - 库存服务
    //    订阅订单事件，扣减库存，与通知服务完全独立
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.ORDER_EVENT, groupId = "group-inventory")
    public void consumeOrderForInventory(String message) {
        log.info("[解耦-库存] 处理订单事件，扣减库存: {}", message);
        store.addConsume(KafkaTopics.ORDER_EVENT, "[库存服务] 扣减库存: " + message, "库存处理");
    }

    /** 应用解耦 - 通知服务（与库存服务用不同 groupId，各自独立消费） */
    @KafkaListener(topics = KafkaTopics.ORDER_EVENT, groupId = "group-notification")
    public void consumeOrderForNotification(String message) {
        log.info("[解耦-通知] 处理订单事件，发送通知: {}", message);
        store.addConsume(KafkaTopics.ORDER_EVENT, "[通知服务] 发送短信/推送: " + message, "通知处理");
    }

    // ════════════════════════════════════════════════════════
    // 4. 异步邮件任务消费
    //    消费者从队列拿到任务后执行耗时的发送邮件操作
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.EMAIL_TASK, groupId = "group-email")
    public void consumeEmailTask(String message) {
        try {
            // 模拟发送邮件耗时（真实场景调用 JavaMailSender 等）
            Thread.sleep(500);
            log.info("[异步] 邮件发送完成: {}", message);
            store.addConsume(KafkaTopics.EMAIL_TASK, "✅ 邮件已发送: " + message, "邮件完成");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ════════════════════════════════════════════════════════
    // 5. 流量削峰消费
    //    消费者按自身节奏处理，避免瞬间高并发压垮下游
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.SECKILL_REQUEST, groupId = "group-seckill")
    public void consumeSeckill(String message) {
        try {
            // 模拟处理耗时（如写库、扣库存），限制消费速度即可削峰
            Thread.sleep(200);
            log.info("[削峰] 处理秒杀请求: {}", message);
            store.addConsume(KafkaTopics.SECKILL_REQUEST, "✅ 秒杀处理完成: " + message, "削峰处理");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ════════════════════════════════════════════════════════
    // 6. 并发消费（多分区）
    //    concurrency = 3 表示启动 3 个线程分别消费 3 个分区，
    //    多线程并行，显著提升吞吐量
    // ════════════════════════════════════════════════════════
    @KafkaListener(
            topics      = KafkaTopics.CONCURRENT_LOG,
            groupId     = "group-concurrent",
            concurrency = "3"   // 3 个线程对应 3 个分区，实现并行消费
    )
    public void consumeConcurrentLog(ConsumerRecord<String, String> record) {
        // ConsumerRecord 可获取分区号，方便日志追踪
        int partition = record.partition();
        log.info("[并发] 分区{} 消费: {}", partition, record.value());
        store.addConsume(KafkaTopics.CONCURRENT_LOG,
                "[分区" + partition + "] " + record.value(), "并发-分区" + partition);
    }

    // ════════════════════════════════════════════════════════
    // 7. 数据同步消费
    //    消费 CDC 事件，同步到目标数据源（缓存/ES/从库等）
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.DB_SYNC, groupId = "group-db-sync")
    public void consumeDbSync(String message) {
        log.info("[数据同步] 同步变更事件: {}", message);
        // 真实场景：解析 op 字段，对目标数据源执行对应的 INSERT/UPDATE/DELETE
        store.addConsume(KafkaTopics.DB_SYNC, "✅ 数据已同步: " + message, "同步完成");
    }

    // ════════════════════════════════════════════════════════
    // 8. 用户行为追踪消费
    //    写入数据仓库或 ClickHouse，用于用户行为分析
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.USER_TRACK, groupId = "group-user-track")
    public void consumeUserTrack(String message) {
        log.info("[追踪] 用户行为入仓: {}", message);
        // 真实场景：写入 ClickHouse/ES/HDFS 等数据仓库
        store.addConsume(KafkaTopics.USER_TRACK, "📊 行为已记录: " + message, "追踪入仓");
    }

    // ════════════════════════════════════════════════════════
    // 9. 死信队列消费
    //    消费失败时转入死信 Topic，避免阻塞正常消息队列
    //    使用手动 ACK（Acknowledgment）控制提交时机
    // ════════════════════════════════════════════════════════
    @KafkaListener(
            topics              = KafkaTopics.DLQ_NORMAL,
            groupId             = "group-dlq",
            containerFactory    = "kafkaListenerContainerFactory"  // 使用默认工厂（可配置 ackMode=MANUAL）
    )
    public void consumeWithDlq(String message) {
        if (message.startsWith("FAIL::")) {
            // 模拟消费失败，将消息转移到死信队列
            String deadMsg = "❌ 消费失败 → 转入死信: " + message.substring(6);
            kafkaTemplate.send(KafkaTopics.DLQ_DEAD, deadMsg);
            store.addConsume(KafkaTopics.DLQ_NORMAL, "消费失败，已转入死信队列: " + message, "转死信");
            store.addProduce(KafkaTopics.DLQ_DEAD, deadMsg, "死信入队");
            log.warn("[死信] 消息处理失败，转入死信队列: {}", message);
        } else {
            // 正常消费
            log.info("[死信演示] 正常消费: {}", message);
            store.addConsume(KafkaTopics.DLQ_NORMAL, "✅ 正常消费成功: " + message, "正常消费");
        }
    }

    /** 死信队列消费者（人工排查/补偿处理） */
    @KafkaListener(topics = KafkaTopics.DLQ_DEAD, groupId = "group-dlq-handler")
    public void consumeDeadLetter(String message) {
        log.warn("[死信处理] 人工处理死信消息: {}", message);
        // 真实场景：告警通知、人工复核、写入异常记录表等
        store.addConsume(KafkaTopics.DLQ_DEAD, "🔧 人工处理死信: " + message, "死信处理");
    }

    // ════════════════════════════════════════════════════════
    // 10. 延迟消息消费
    //     消息到达时间即为预期执行时间（生产者已延迟投递）
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.DELAY_MESSAGE, groupId = "group-delay")
    public void consumeDelayMessage(String message) {
        log.info("[延迟] 延迟消息已到期，开始处理: {}", message);
        store.addConsume(KafkaTopics.DELAY_MESSAGE, "⏰ 延迟消息触发: " + message, "延迟到期");
    }

    // ════════════════════════════════════════════════════════
    // 11. 消息回溯消费
    //     正常消费回溯 Topic 的消息
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.REPLAY_TOPIC, groupId = "group-replay")
    public void consumeReplay(String message) {
        log.info("[回溯] 消费消息: {}", message);
        store.addConsume(KafkaTopics.REPLAY_TOPIC, "📜 " + message, "已消费");
    }

    // ════════════════════════════════════════════════════════
    // 12. 事务消息消费
    //     只有事务提交成功的消息才会被消费者看到
    //     （isolation.level=read_committed）
    // ════════════════════════════════════════════════════════
    @KafkaListener(topics = KafkaTopics.TRANSACTION_TOPIC, groupId = "group-transaction")
    public void consumeTransaction(String message) {
        log.info("[事务] 消费已提交的事务消息: {}", message);
        store.addConsume(KafkaTopics.TRANSACTION_TOPIC, "✅ 事务消息已提交并消费: " + message, "事务消费");
    }
}