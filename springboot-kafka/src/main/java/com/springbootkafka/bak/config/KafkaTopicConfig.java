//package com.springbootkafka.bak.config;
//
//import org.apache.kafka.clients.admin.NewTopic;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.kafka.config.TopicBuilder;
//
///**
// * Kafka Topic 配置 - JDK21 用 interface 常量替代 class 常量
// */
//@Configuration
//public class KafkaTopicConfig {
//
//    public interface Topics {
//        String ORDER        = "jdk21-topic-order";
//        String NOTIFICATION = "jdk21-topic-notification";
//        String LOG          = "jdk21-topic-log";
//        String VIRTUAL      = "jdk21-topic-virtual"; // 虚拟线程演示专用
//    }
//
//    @Bean
//    public NewTopic orderTopic() {
//        return TopicBuilder.name(Topics.ORDER).partitions(3).replicas(1).build();
//    }
//
//    @Bean
//    public NewTopic notificationTopic() {
//        return TopicBuilder.name(Topics.NOTIFICATION).partitions(2).replicas(1).build();
//    }
//
//    @Bean
//    public NewTopic logTopic() {
//        return TopicBuilder.name(Topics.LOG).partitions(1).replicas(1).build();
//    }
//
//    @Bean
//    public NewTopic virtualTopic() {
//        return TopicBuilder.name(Topics.VIRTUAL).partitions(3).replicas(1).build();
//    }
//}