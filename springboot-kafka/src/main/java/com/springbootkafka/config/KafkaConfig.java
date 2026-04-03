package com.springbootkafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.transaction.KafkaTransactionManager;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka 配置类
 * 统一创建 Topic、配置普通生产者和事务生产者
 *
 * ⚠️ 修复说明：
 *   原代码只定义了事务工厂（transactionalProducerFactory），没有定义普通工厂。
 *   Spring Boot 自动配置虽然会创建默认 ProducerFactory，但我们又自定义了一个带
 *   TRANSACTIONAL_ID_CONFIG 的工厂，导致注入时产生歧义，普通 KafkaTemplate 也
 *   拿到了事务工厂，非事务场景发消息就报 "No transaction is in process" 错误。
 *
 *   修复方案：
 *   1. 显式定义普通 ProducerFactory，加 @Primary 作为默认注入
 *   2. 显式定义普通 KafkaTemplate，加 @Primary 作为默认注入
 *   3. 事务工厂和事务 Template 用 @Qualifier 命名区分
 *   4. KafkaTransactionManager 明确绑定到事务工厂
 */
@Configuration
public class KafkaConfig {

    // ════════════════════════════════════════════════════════
    // 自动创建所有演示 Topic
    // ════════════════════════════════════════════════════════

    /** 点对点 Topic，1 个分区 */
    @Bean
    public NewTopic topicP2P() {
        return TopicBuilder.name(KafkaTopics.POINT_TO_POINT).partitions(1).replicas(1).build();
    }

    /** 广播 Topic，1 个分区 */
    @Bean
    public NewTopic topicBroadcast() {
        return TopicBuilder.name(KafkaTopics.BROADCAST).partitions(1).replicas(1).build();
    }

    /** 订单事件 Topic */
    @Bean
    public NewTopic topicOrder() {
        return TopicBuilder.name(KafkaTopics.ORDER_EVENT).partitions(1).replicas(1).build();
    }

    /** 邮件异步 Topic */
    @Bean
    public NewTopic topicEmail() {
        return TopicBuilder.name(KafkaTopics.EMAIL_TASK).partitions(1).replicas(1).build();
    }

    /** 秒杀削峰 Topic */
    @Bean
    public NewTopic topicSeckill() {
        return TopicBuilder.name(KafkaTopics.SECKILL_REQUEST).partitions(1).replicas(1).build();
    }

    /** 并发日志 Topic，3 个分区实现并行消费 */
    @Bean
    public NewTopic topicConcurrent() {
        return TopicBuilder.name(KafkaTopics.CONCURRENT_LOG).partitions(3).replicas(1).build();
    }

    /** 数据同步 Topic */
    @Bean
    public NewTopic topicDbSync() {
        return TopicBuilder.name(KafkaTopics.DB_SYNC).partitions(1).replicas(1).build();
    }

    /** 用户行为追踪 Topic */
    @Bean
    public NewTopic topicUserTrack() {
        return TopicBuilder.name(KafkaTopics.USER_TRACK).partitions(1).replicas(1).build();
    }

    /** 正常消息 Topic（死信演示用） */
    @Bean
    public NewTopic topicDlqNormal() {
        return TopicBuilder.name(KafkaTopics.DLQ_NORMAL).partitions(1).replicas(1).build();
    }

    /** 死信队列 Topic */
    @Bean
    public NewTopic topicDlqDead() {
        return TopicBuilder.name(KafkaTopics.DLQ_DEAD).partitions(1).replicas(1).build();
    }

    /** 延迟消息 Topic */
    @Bean
    public NewTopic topicDelay() {
        return TopicBuilder.name(KafkaTopics.DELAY_MESSAGE).partitions(1).replicas(1).build();
    }

    /** 消息回溯 Topic */
    @Bean
    public NewTopic topicReplay() {
        return TopicBuilder.name(KafkaTopics.REPLAY_TOPIC).partitions(1).replicas(1).build();
    }

    /** 事务消息 Topic */
    @Bean
    public NewTopic topicTransaction() {
        return TopicBuilder.name(KafkaTopics.TRANSACTION_TOPIC).partitions(1).replicas(1).build();
    }

    // ════════════════════════════════════════════════════════
    // 普通生产者配置（@Primary，大多数场景使用这个）
    // ════════════════════════════════════════════════════════

    /**
     * 普通 ProducerFactory（无事务）
     *
     * @Primary 确保当有多个 ProducerFactory Bean 时，
     * Spring 默认注入这个普通工厂，而不是事务工厂。
     * 这样普通的 KafkaTemplate 就不会要求在事务上下文中使用。
     */
    @Bean
    @Primary
    public ProducerFactory<String, String> producerFactory(KafkaProperties kafkaProperties) {
        // 从 application.yml 的 spring.kafka.producer 读取基础配置
        Map<String, Object> props = new HashMap<>(kafkaProperties.buildProducerProperties(null));
        // 明确指定序列化方式（yml 里已配置，这里再显式设置一遍确保正确）
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,   StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        // ⚠️ 不设置 TRANSACTIONAL_ID_CONFIG，普通工厂不开启事务
        return new DefaultKafkaProducerFactory<>(props);
    }

    /**
     * 普通 KafkaTemplate（非事务，用于绝大多数消息发送场景）
     *
     * @Primary 确保 @Autowired KafkaTemplate 默认注入此 Bean，
     * 而不是事务专用的 transactionalKafkaTemplate。
     */
    @Bean
    @Primary
    public KafkaTemplate<String, String> kafkaTemplate(
            // 明确指定注入普通工厂，避免注入到事务工厂
            @Qualifier("producerFactory") ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    // ════════════════════════════════════════════════════════
    // 事务生产者配置（仅用于场景12：事务消息）
    // ════════════════════════════════════════════════════════

    /**
     * 事务专用 ProducerFactory
     *
     * 与普通工厂的区别：
     *   1. 设置了 TRANSACTIONAL_ID_CONFIG（事务ID前缀）
     *   2. acks=all（事务要求所有副本确认）
     *   3. 调用了 setTransactionIdPrefix
     *
     * 注意：没有 @Primary，不会被默认注入，
     * 只有通过 @Qualifier("transactionalProducerFactory") 才能拿到。
     */
    @Bean("transactionalProducerFactory")
    public ProducerFactory<String, String> transactionalProducerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> props = new HashMap<>(kafkaProperties.buildProducerProperties(null));
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,   StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        // 设置事务ID前缀，Kafka Broker 用此识别同一个事务生产者实例
        props.put(ProducerConfig.TRANSACTIONAL_ID_CONFIG, "tx-producer-");
        // 事务场景必须 acks=all，确保消息不丢失
        props.put(ProducerConfig.ACKS_CONFIG, "all");

        var factory = new DefaultKafkaProducerFactory<String, String>(props);
        // Spring Kafka 要求事务工厂必须调用此方法设置前缀
        factory.setTransactionIdPrefix("tx-producer-");
        return factory;
    }

    /**
     * 事务专用 KafkaTemplate
     *
     * 仅在 KafkaProducer.sendTransactional() 中通过
     * @Qualifier("transactionalKafkaTemplate") 注入使用，
     * 配合 @Transactional("kafkaTransactionManager") 完成事务发送。
     */
    @Bean("transactionalKafkaTemplate")
    public KafkaTemplate<String, String> transactionalKafkaTemplate(
            @Qualifier("transactionalProducerFactory") ProducerFactory<String, String> transactionalProducerFactory) {
        return new KafkaTemplate<>(transactionalProducerFactory);
    }

    /**
     * Kafka 事务管理器
     *
     * 明确绑定到事务工厂（通过 @Qualifier），
     * 配合 @Transactional("kafkaTransactionManager") 使用，
     * 确保多条消息在同一事务内原子提交或回滚。
     */
    @Bean
    public KafkaTransactionManager<String, String> kafkaTransactionManager(
            @Qualifier("transactionalProducerFactory") ProducerFactory<String, String> transactionalProducerFactory) {
        return new KafkaTransactionManager<>(transactionalProducerFactory);
    }
}