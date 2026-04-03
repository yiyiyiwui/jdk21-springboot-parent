package com.springbootkafka.config;

/**
 * Kafka Topic 常量统一管理
 * 所有 Topic 名称集中定义，避免硬编码散落各处
 */
public class KafkaTopics {

    // ── 基础消息 ──────────────────────────────────────────
    /** 点对点消息（一对一） */
    public static final String POINT_TO_POINT   = "topic.point-to-point";

    /** 广播消息（一对多，多个消费者组都能收到） */
    public static final String BROADCAST         = "topic.broadcast";

    // ── 业务解耦 ──────────────────────────────────────────
    /** 订单事件：下单后发布，由库存/通知等服务各自消费，实现应用解耦 */
    public static final String ORDER_EVENT       = "topic.order-event";

    // ── 异步处理 ──────────────────────────────────────────
    /** 邮件发送任务：接口立即返回，消费者异步发送邮件 */
    public static final String EMAIL_TASK        = "topic.email-task";

    // ── 流量削峰 ──────────────────────────────────────────
    /** 秒杀请求：高并发请求先写 Kafka，消费者按节奏处理 */
    public static final String SECKILL_REQUEST   = "topic.seckill-request";

    // ── 并发处理（多分区并行） ────────────────────────────
    /** 并发日志：3 个分区，3 个消费者并行消费，提升吞吐 */
    public static final String CONCURRENT_LOG    = "topic.concurrent-log";

    // ── 数据同步 ──────────────────────────────────────────
    /** 数据库变更事件（模拟 CDC）：下游服务同步数据用 */
    public static final String DB_SYNC           = "topic.db-sync";

    // ── 用户行为追踪 ──────────────────────────────────────
    /** 用户行为埋点：点击、浏览等行为上报，用于数据分析 */
    public static final String USER_TRACK        = "topic.user-track";

    // ── 死信队列 ──────────────────────────────────────────
    /** 正常业务消息，消费失败后转入死信队列 */
    public static final String DLQ_NORMAL        = "topic.dlq-normal";
    /** 死信队列：存放多次重试仍失败的消息，人工排查用 */
    public static final String DLQ_DEAD          = "topic.dlq-dead";

    // ── 延迟消息（模拟） ──────────────────────────────────
    /** 延迟调度 Topic：用时间戳判断是否到期，模拟延迟消费 */
    public static final String DELAY_MESSAGE     = "topic.delay-message";

    // ── 消息回溯 ──────────────────────────────────────────
    /** 回溯 Topic：演示通过 Offset 重置重新消费历史消息 */
    public static final String REPLAY_TOPIC      = "topic.replay";

    // ── 事务消息 ──────────────────────────────────────────
    /** 事务消息：演示 Kafka 事务，确保"恰好一次"语义 */
    public static final String TRANSACTION_TOPIC = "topic.transaction";

    private KafkaTopics() {}
}