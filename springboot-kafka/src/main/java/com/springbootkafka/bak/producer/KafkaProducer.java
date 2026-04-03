//package com.springbootkafka.bak.producer;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.springbootkafka.bak.config.KafkaTopicConfig;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.kafka.core.KafkaTemplate;
//import org.springframework.stereotype.Component;
//
///**
// * Kafka Producer - JDK21 使用 CompletableFuture 代替旧版 ListenableFuture
// */
//@Slf4j
//@Component
//@RequiredArgsConstructor
//public class KafkaProducer {
//
//    private final KafkaTemplate<String, String> kafkaTemplate;
//    private final ObjectMapper objectMapper;
//
//    /**
//     * 发送消息（Spring Boot 3 / Spring Kafka 3.x 返回 CompletableFuture）
//     */
//    public void sendMessage(String topic, String message) {
//        kafkaTemplate.send(topic, message)
//                .whenComplete((result, ex) -> {
//                    if (ex == null) {
//                        log.info("发送成功 topic={} partition={} offset={}",
//                                topic,
//                                result.getRecordMetadata().partition(),
//                                result.getRecordMetadata().offset());
//                    } else {
//                        log.error("发送失败 topic={} error={}", topic, ex.getMessage());
//                    }
//                });
//    }
//
//    public void sendMessageWithKey(String topic, String key, String message) {
//        kafkaTemplate.send(topic, key, message)
//                .whenComplete((result, ex) -> {
//                    if (ex == null) {
//                        log.info("有序发送成功 key={} partition={}", key,
//                                result.getRecordMetadata().partition());
//                    } else {
//                        log.error("有序发送失败 key={}", key, ex);
//                    }
//                });
//    }
//
//    public <T> void sendObject(String topic, String key, T object) {
//        try {
//            String json = objectMapper.writeValueAsString(object);
//            sendMessageWithKey(topic, key, json);
//        } catch (Exception e) {
//            log.error("序列化失败: {}", e.getMessage());
//        }
//    }
//
//    public void sendOrderMessage(String orderId, Object orderData) {
//        sendObject(KafkaTopicConfig.Topics.ORDER, orderId, orderData);
//    }
//
//    public void sendNotification(String userId, String content) {
//        sendMessageWithKey(KafkaTopicConfig.Topics.NOTIFICATION, userId, content);
//    }
//
//    public void sendLog(String logContent) {
//        kafkaTemplate.send(KafkaTopicConfig.Topics.LOG, logContent);
//    }
//
//    /**
//     * 虚拟线程演示：批量发送，JDK21 虚拟线程不阻塞平台线程
//     */
//    public void sendBatchWithVirtualThread(int count) {
//        // JDK21: Thread.ofVirtual().start() 启动虚拟线程
//        Thread.ofVirtual().name("vt-kafka-sender").start(() -> {
//            for (int i = 1; i <= count; i++) {
//                sendLog("[VirtualThread] 批量日志 #" + i);
//            }
//            log.info("虚拟线程批量发送完成: {} 条", count);
//        });
//    }
//}