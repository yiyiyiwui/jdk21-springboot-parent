//package com.springbootkafka.bak.consumer;
//
//import com.springbootkafka.bak.config.KafkaTopicConfig;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.kafka.clients.consumer.ConsumerRecord;
//import org.springframework.kafka.annotation.KafkaListener;
//import org.springframework.kafka.support.Acknowledgment;
//import org.springframework.kafka.support.KafkaHeaders;
//import org.springframework.messaging.handler.annotation.Header;
//import org.springframework.stereotype.Component;
//
//import java.util.List;
//
///**
// * Kafka Consumer - JDK21 虚拟线程 + 新语法糖
// */
//@Slf4j
//@Component
//public class KafkaConsumer {
//
//    @KafkaListener(topics = KafkaTopicConfig.Topics.ORDER, groupId = "jdk21-order-group")
//    public void consumeOrder(ConsumerRecord<String, String> record, Acknowledgment ack) {
//        try {
//            // JDK21 文本块展示日志
//            log.info("""
//                    【订单消费】
//                      topic     = {}
//                      partition = {}
//                      offset    = {}
//                      key       = {}
//                      value     = {}
//                    """,
//                    record.topic(), record.partition(), record.offset(),
//                    record.key(), record.value());
//            ack.acknowledge();
//        } catch (Exception e) {
//            log.error("订单消费失败: {}", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = KafkaTopicConfig.Topics.NOTIFICATION, groupId = "jdk21-notification-group")
//    public void consumeNotification(
//            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
//            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
//            @Header(KafkaHeaders.OFFSET) long offset,
//            String message,
//            Acknowledgment ack) {
//        log.info("【通知消费】topic={} partition={} offset={} msg={}", topic, partition, offset, message);
//        ack.acknowledge();
//    }
//
//    @KafkaListener(topics = KafkaTopicConfig.Topics.LOG, groupId = "jdk21-log-group",
//            containerFactory = "batchKafkaListenerContainerFactory")
//    public void consumeLogBatch(List<ConsumerRecord<String, String>> records, Acknowledgment ack) {
//        log.info("【批量日志消费】批次大小={}", records.size());
//        // JDK21 stream + pattern matching 结合
//        records.stream()
//                .map(ConsumerRecord::value)
//                .forEach(v -> log.debug("  日志: {}", v));
//        ack.acknowledge();
//    }
//
//    @KafkaListener(topics = KafkaTopicConfig.Topics.VIRTUAL, groupId = "jdk21-virtual-group")
//    public void consumeVirtualThread(ConsumerRecord<String, String> record, Acknowledgment ack) {
//        // 在虚拟线程中消费（需配合 spring.threads.virtual.enabled=true）
//        log.info("【虚拟线程消费】thread={} value={}",
//                Thread.currentThread().isVirtual() ? "VirtualThread" : "PlatformThread",
//                record.value());
//        ack.acknowledge();
//    }
//}