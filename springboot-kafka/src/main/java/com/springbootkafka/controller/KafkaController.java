package com.springbootkafka.controller;

import com.springbootkafka.config.KafkaTopics;
import com.springbootkafka.service.KafkaConsumerReplayService;
import com.springbootkafka.service.KafkaProducer;
import com.springbootkafka.util.KafkaMessageStore;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kafka Controller - JDK21
 * 
 * 涵盖 Kafka 开发中最常见的 12 种使用场景：
 *   1.  点对点消息（一对一）
 *   2.  广播消息（一对多）
 *   3.  应用解耦
 *   4.  异步处理
 *   5.  流量削峰
 *   6.  并发处理（多分区）
 *   7.  数据同步（CDC）
 *   8.  用户行为追踪
 *   9.  死信队列
 *   10. 延迟消息
 *   11. 消息回溯
 *   12. 事务消息
 */
@Tag(name = "Kafka 演示")
@RestController
@RequestMapping("/kafka")
@RequiredArgsConstructor
@Slf4j
public class KafkaController {

    private final KafkaProducer kafkaProducer;
    private final KafkaMessageStore messageStore;
    private final KafkaConsumerReplayService replayService;

    // ─────────────────────────────────────────────────────────
    // 公共：消息面板查询接口（前端轮询用）
    // ─────────────────────────────────────────────────────────

    /**
     * 查询所有消息记录（生产 + 消费，最新在前）
     * 前端定时轮询此接口刷新"消息面板"
     */
    @GetMapping("/messages")
    @Operation(summary = "查询所有消息记录")
    public List<KafkaMessageStore.MsgRecord> getAllMessages() {
        log.info("前端定时轮询此接口刷新:{}", messageStore.getAll());
        return messageStore.getAll();
    }

    /**
     * 查询指定 Topic 的消息记录
     */
    @GetMapping("/messages/{topic}")
    @Operation(summary = "查询指定 Topic 消息记录")
    public List<KafkaMessageStore.MsgRecord> getByTopic(@PathVariable String topic) {
        // topic 路径参数用 . 替换 - 防止路由冲突，调用时前端将 . 编码为 _
        return messageStore.getByTopic(topic.replace("_", "."));
    }

    /**
     * 清空所有消息记录
     */
    @DeleteMapping("/messages")
    @Operation(summary = "清空消息记录")
    public Map<String, String> clearMessages() {
        messageStore.clear();
        return Map.of("msg", "已清空");
    }

    // ─────────────────────────────────────────────────────────
    // 场景 1：点对点消息（一对一）
    // 一个生产者发送，同一消费者组内只有一个消费者实例接收
    // ─────────────────────────────────────────────────────────

    /**
     * 发送点对点消息
     * 同一消费者组内消息只被消费一次（某一个实例消费）
     */
    @PostMapping("/p2p")
    @Operation(summary = "点对点消息（一对一）")
    public Map<String, Object> sendP2P(@RequestBody Map<String, String> body) {
        String msg = body.getOrDefault("message", "Hello P2P " + System.currentTimeMillis());
        kafkaProducer.sendPointToPoint(msg);
        return Map.of(
                "scene",   "点对点消息",
                "topic",   KafkaTopics.POINT_TO_POINT,
                "message", msg,
                "desc",    "同一消费者组内，只有一个消费者实例会收到此消息"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 2：广播消息（一对多）
    // 不同消费者组各自都能收到完整消息
    // ─────────────────────────────────────────────────────────

    /**
     * 发送广播消息
     * 消费者组 A 和消费者组 B 都会各自收到一份完整消息
     */
    @PostMapping("/broadcast")
    @Operation(summary = "广播消息（一对多）")
    public Map<String, Object> sendBroadcast(@RequestBody Map<String, String> body) {
        String msg = body.getOrDefault("message", "广播消息 " + System.currentTimeMillis());
        kafkaProducer.sendBroadcast(msg);
        return Map.of(
                "scene",   "广播消息",
                "topic",   KafkaTopics.BROADCAST,
                "message", msg,
                "desc",    "消费者组A 和 消费者组B 都会各自收到这条消息，互不影响"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 3：应用解耦
    // 下单 → 发布 OrderEvent → 库存服务和通知服务各自订阅
    // ─────────────────────────────────────────────────────────

    /**
     * 模拟下单，发布订单事件
     * 库存服务（扣减库存）和通知服务（发送短信）各自订阅，互不耦合
     */
    @PostMapping("/decouple/order")
    @Operation(summary = "应用解耦 - 发布订单事件")
    public Map<String, Object> placeOrder(@RequestBody Map<String, Object> body) {
        String orderId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String product = (String) body.getOrDefault("product", "商品A");
        int    qty     = (int)   body.getOrDefault("qty", 1);
        kafkaProducer.sendOrderEvent(orderId, product, qty);
        return Map.of(
                "scene",   "应用解耦",
                "orderId", orderId,
                "product", product,
                "qty",     qty,
                "desc",    "订单事件已发布，库存服务和通知服务将各自独立消费"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 4：异步处理
    // 接口立即返回，邮件发送任务异步执行
    // ─────────────────────────────────────────────────────────

    /**
     * 提交邮件发送任务
     * 接口立即返回（不等待邮件发出），消费者异步处理耗时操作
     */
    @PostMapping("/async/email")
    @Operation(summary = "异步处理 - 邮件任务")
    public Map<String, Object> sendEmailAsync(@RequestBody Map<String, String> body) {
        String to      = body.getOrDefault("to", "user@example.com");
        String subject = body.getOrDefault("subject", "欢迎注册");
        kafkaProducer.sendEmailTask(to, subject);
        return Map.of(
                "scene",   "异步处理",
                "to",      to,
                "subject", subject,
                "desc",    "接口已立即返回，邮件将由消费者异步发送（模拟耗时500ms）"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 5：流量削峰
    // 高并发请求先写入 Kafka，消费者按节奏处理
    // ─────────────────────────────────────────────────────────

    /**
     * 模拟秒杀：批量发送 N 条请求到 Kafka
     * 消费者匀速处理，保护下游数据库不被高并发击穿
     */
    @PostMapping("/peak-shaving/seckill")
    @Operation(summary = "流量削峰 - 秒杀场景")
    public Map<String, Object> seckill(@RequestBody Map<String, Object> body) {
        String itemId = (String) body.getOrDefault("itemId", "ITEM-" + System.currentTimeMillis() % 1000);
        int    count  = Math.min((int) body.getOrDefault("count", 10), 50); // 最多50条防止压测
        int    sent   = kafkaProducer.sendSeckillBurst(itemId, count);
        return Map.of(
                "scene",  "流量削峰",
                "itemId", itemId,
                "sent",   sent,
                "desc",   sent + " 条秒杀请求已进入 Kafka，消费者将匀速处理（每条~200ms）"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 6：并发处理（多分区）
    // 3 个分区 × 3 个消费者线程，并行消费
    // ─────────────────────────────────────────────────────────

    /**
     * 发送并发日志
     * 消息按 partitionKey 分配到不同分区，多消费者并行处理
     */
    @PostMapping("/concurrent/log")
    @Operation(summary = "并发处理 - 多分区并行")
    public Map<String, Object> sendLog(@RequestBody Map<String, Object> body) {
        String content      = (String) body.getOrDefault("content", "日志内容 " + System.currentTimeMillis());
        int    partitionKey = (int) body.getOrDefault("partitionKey", (int)(Math.random() * 100));
        kafkaProducer.sendConcurrentLog(content, partitionKey);
        return Map.of(
                "scene",        "并发处理",
                "content",      content,
                "partitionKey", partitionKey,
                "partition",    Math.abs(partitionKey) % 3,
                "desc",         "3个分区×3个消费者线程并行消费，实现高吞吐"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 7：数据同步（模拟 CDC）
    // 数据库变更 → Kafka → 下游数据源同步
    // ─────────────────────────────────────────────────────────

    /**
     * 模拟数据库变更事件（Binlog/CDC）
     * 下游通过消费此 Topic 实现缓存、ES、从库等数据同步
     */
    @PostMapping("/sync/db-change")
    @Operation(summary = "数据同步 - 模拟CDC事件")
    public Map<String, Object> dbChange(@RequestBody Map<String, String> body) {
        String table  = body.getOrDefault("table", "user");
        String op     = body.getOrDefault("op", "UPDATE");
        String record = body.getOrDefault("record", "{\"id\":1,\"name\":\"张三\"}");
        kafkaProducer.sendDbSyncEvent(table, op, record);
        return Map.of(
                "scene",  "数据同步",
                "table",  table,
                "op",     op,
                "record", record,
                "desc",   "模拟 Binlog 变更事件，消费者同步到缓存/ES/从库"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 8：用户行为追踪
    // 前端埋点 → Kafka → 数据仓库分析
    // ─────────────────────────────────────────────────────────

    /**
     * 上报用户行为埋点
     * 用于数据分析、用户画像、推荐系统等
     */
    @PostMapping("/track/action")
    @Operation(summary = "用户行为追踪 - 埋点上报")
    public Map<String, Object> trackAction(@RequestBody Map<String, String> body) {
        String userId = body.getOrDefault("userId", "user_" + (int)(Math.random() * 1000));
        String action = body.getOrDefault("action", "CLICK");
        String page   = body.getOrDefault("page", "/home");
        kafkaProducer.trackUserAction(userId, action, page);
        return Map.of(
                "scene",  "用户行为追踪",
                "userId", userId,
                "action", action,
                "page",   page,
                "desc",   "用户行为事件已上报，消费者写入数据仓库用于分析"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 9：死信队列
    // 消费失败的消息转入死信 Topic，不阻塞正常队列
    // ─────────────────────────────────────────────────────────

    /**
     * 发送消息（可模拟消费失败 → 进入死信队列）
     * shouldFail=true 时消费者会故意失败，消息转移到死信队列
     */
    @PostMapping("/dlq/send")
    @Operation(summary = "死信队列演示")
    public Map<String, Object> sendDlqDemo(@RequestBody Map<String, Object> body) {
        String  message    = (String)  body.getOrDefault("message", "测试消息 " + System.currentTimeMillis());
        boolean shouldFail = (boolean) body.getOrDefault("shouldFail", false);
        kafkaProducer.sendToDlqDemo(message, shouldFail);
        return Map.of(
                "scene",      "死信队列",
                "message",    message,
                "shouldFail", shouldFail,
                "desc",       shouldFail ? "消费者将失败，消息会转入死信队列" : "消费者将正常消费此消息"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 10：延迟消息
    // N 秒后消息才会被投递到 Kafka（虚拟线程实现）
    // ─────────────────────────────────────────────────────────

    /**
     * 发送延迟消息
     * 使用 JDK21 虚拟线程延迟 N 秒后投递，模拟延迟队列
     * 真实生产建议使用 RocketMQ 延迟消息或 Redisson DelayQueue
     */
    @PostMapping("/delay/send")
    @Operation(summary = "延迟消息（虚拟线程模拟）")
    public Map<String, Object> sendDelay(@RequestBody Map<String, Object> body) {
        String message      = (String) body.getOrDefault("message", "订单超时提醒");
        int    delaySeconds = Math.min((int) body.getOrDefault("delaySeconds", 5), 30); // 最多30s
        kafkaProducer.sendDelayMessage(message, delaySeconds);
        return Map.of(
                "scene",        "延迟消息",
                "message",      message,
                "delaySeconds", delaySeconds,
                "desc",         "消息将在 " + delaySeconds + " 秒后到达消费者（JDK21虚拟线程实现）"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 11：消息回溯
    // 通过重置 Consumer Group Offset 重新消费历史消息
    // ─────────────────────────────────────────────────────────

    /**
     * 发送历史消息到回溯 Topic
     * 可配合 Offset 重置接口演示重新消费
     */
    @PostMapping("/replay/produce")
    @Operation(summary = "消息回溯 - 发送历史消息")
    public Map<String, Object> sendReplay(@RequestBody Map<String, Object> body) {
        int count = Math.min((int) body.getOrDefault("count", 5), 20);
        int sent  = kafkaProducer.sendReplayMessages(count);
        return Map.of(
                "scene", "消息回溯",
                "sent",  sent,
                "desc",  "已发送 " + sent + " 条历史消息，可通过重置 Offset 重新消费"
        );
    }

    /**
     * 重置 Consumer Group Offset 到最早位置
     * 执行后消费者将重新消费 Topic 中的所有历史消息
     * 注意：必须先停止消费者组才能重置（此处暂停组内消费者实现）
     */
    @PostMapping("/replay/reset-offset")
    @Operation(summary = "消息回溯 - 重置 Offset 到最早")
    public Map<String, Object> resetOffset() {
        replayService.resetOffsetToEarliest();
        return Map.of(
                "scene", "消息回溯",
                "desc",  "Offset 已重置到最早，消费者组将重新消费所有历史消息"
        );
    }

    // ─────────────────────────────────────────────────────────
    // 场景 12：事务消息
    // 原子性发送多条消息，要么全部提交，要么全部回滚
    // ─────────────────────────────────────────────────────────

    /**
     * 发送事务消息
     * rollback=true 时触发异常，所有消息回滚（消费者看不到）
     * rollback=false 时所有消息原子提交
     */
    @PostMapping("/transaction/send")
    @Operation(summary = "事务消息（Exactly Once）")
    public Map<String, Object> sendTransactional(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<String> messages = (List<String>) body.getOrDefault("messages",
                List.of("事务消息1", "事务消息2", "事务消息3"));
        boolean rollback = (boolean) body.getOrDefault("rollback", false);

        try {
            kafkaProducer.sendTransactional(messages, rollback);
            return Map.of(
                    "scene",    "事务消息",
                    "status",   "COMMITTED",
                    "messages", messages,
                    "desc",     "事务提交成功，" + messages.size() + " 条消息均已写入 Kafka"
            );
        } catch (Exception e) {
            return Map.of(
                    "scene",    "事务消息",
                    "status",   "ROLLED_BACK",
                    "messages", messages,
                    "desc",     "事务回滚！所有消息均已撤回，消费者不会收到任何消息"
            );
        }
    }
}