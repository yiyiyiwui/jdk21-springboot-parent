//package com.springbootkafka.bak.config;
//
//import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
//import org.springframework.kafka.core.ConsumerFactory;
//import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
//import org.springframework.kafka.listener.ContainerProperties;
//
///**
// * Kafka 批量消费配置 - JDK21 (Spring Boot 3.x API 略有变化)
// */
//@Configuration
//public class KafkaBatchConfig {
//
//    @Bean
//    public ConcurrentKafkaListenerContainerFactory<String, String> batchKafkaListenerContainerFactory(
//            KafkaProperties kafkaProperties) {
//
//        ConsumerFactory<String, String> consumerFactory =
//                new DefaultKafkaConsumerFactory<>(kafkaProperties.buildConsumerProperties(null));
//
//        ConcurrentKafkaListenerContainerFactory<String, String> factory =
//                new ConcurrentKafkaListenerContainerFactory<>();
//        factory.setConsumerFactory(consumerFactory);
//        factory.setBatchListener(true);
//        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
//        factory.getContainerProperties().setPollTimeout(3000);
//        return factory;
//    }
//}