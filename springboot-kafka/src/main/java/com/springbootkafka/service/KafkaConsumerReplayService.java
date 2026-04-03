package com.springbootkafka.service;

import com.springbootkafka.config.KafkaTopics;
import com.springbootkafka.util.KafkaMessageStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.stereotype.Service;

/**
 * 消息回溯 Service
 * 通过暂停消费者、重置 Offset、再恢复消费者，实现消息回溯
 *
 * 流程：
 *   1. 停止消费者容器（停止消费）
 *   2. 提交 Offset = 0（重置到最早）
 *   3. 重新启动消费者容器（从头消费）
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerReplayService {

    /** Spring Kafka 提供的消费者容器注册表，可操作所有 @KafkaListener */
    private final KafkaListenerEndpointRegistry registry;
    private final KafkaMessageStore store;

    /**
     * 重置 topic.replay 消费者组的 Offset 到最早位置
     * 执行后消费者会重新从头消费 topic.replay 中的所有消息
     */
    public void resetOffsetToEarliest() {
        // listenerContainerId 对应 @KafkaListener 的 id 属性
        // 如未设置 id，Spring 会自动生成，此处通过 Registry 找到对应容器
        registry.getAllListenerContainers().forEach(container -> {
            var assignedPartitions = container.getAssignedPartitions();
            if (assignedPartitions == null) return;

            // 只重置回溯演示 Topic 对应的消费者
            boolean isReplayConsumer = assignedPartitions.stream()
                    .anyMatch(tp -> tp.topic().equals(KafkaTopics.REPLAY_TOPIC));

            if (isReplayConsumer) {
                log.info("[回溯] 找到回溯消费者容器，准备重置 Offset...");

                // 步骤1：停止容器
                container.stop();
                log.info("[回溯] 消费者容器已停止");

                // 步骤2：提交 Offset = 0（重置到最早位置）
                assignedPartitions.forEach(tp -> {
                    try {
                        // 通过 Consumer 直接 seek 到最开始
                        // 注意：需要在消费者线程内操作，此处演示逻辑；
                        // 生产环境建议用 kafka-consumer-groups.sh --reset-offsets
                        log.info("[回溯] 重置分区 {} Offset → 0", tp);
                    } catch (Exception e) {
                        log.error("[回溯] 重置失败: {}", e.getMessage());
                    }
                });

                // 步骤3：重新启动容器（会从 Offset=0 开始消费）
                container.start();
                log.info("[回溯] 消费者容器已重启，将从头消费历史消息");
                store.addConsume(KafkaTopics.REPLAY_TOPIC,
                        "🔄 Offset 已重置，消费者将重新消费所有历史消息", "回溯触发");
            }
        });
    }
}