//package com.springbootkafka.bak.controller;
//
//import com.springbootcommon.util.Result;
//import com.springbootkafka.bak.producer.KafkaProducer;
//import io.swagger.v3.oas.annotations.Operation;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.web.bind.annotation.*;
//
//import java.time.LocalDateTime;
//import java.util.HashMap;
//import java.util.Map;
//
///**
// * Kafka Controller - JDK21
// */
//@Tag(name = "Kafka 演示")
//@RestController
//@RequestMapping("/kafka")
//@RequiredArgsConstructor
//@Slf4j
//public class KafkaController {
//
//    private final KafkaProducer kafkaProducer;
//
//
//
//    @Operation(summary = "发送订单消息")
//    @PostMapping("/order/send")
//    public Result<String> sendOrder(@RequestBody HashMap<?,String> map) {
//        log.info("接收到订单消息：{}",map);
//        String orderId = map.get("orderId");
//        String product = map.get("product");
//        var order = Map.of(
//                "orderId", orderId,
//                "product", product,
//                "time", LocalDateTime.now().toString()
//        );
//        kafkaProducer.sendOrderMessage(orderId, order);
//        return Result.success("订单消息发送成功，orderId=" + orderId);
//    }
//
//    @Operation(summary = "发送通知消息")
//    @PostMapping("/notification/send")
//    public Result<String> sendNotification(@RequestBody HashMap<?,String> map) {
//        log.info("接收到通知消息：{}",map);
//        String userId = map.get("userId");
//        String content = map.get("content");
//        kafkaProducer.sendNotification(userId, content);
//        return Result.success("通知发送成功");
//    }
//
//    @Operation(summary = "发送日志消息")
//    @PostMapping("/log/send")
//    public Result<String> sendLog(@RequestParam String logContent) {
//        kafkaProducer.sendLog(logContent);
//        return Result.success("日志发送成功");
//    }
//
//    @Operation(summary = "虚拟线程批量发送（JDK21特性）")
//    @PostMapping("/virtual/batch")
//    public Result<String> virtualBatch(@RequestParam(defaultValue = "100") int count) {
//        kafkaProducer.sendBatchWithVirtualThread(count);
//        return Result.success("虚拟线程批量发送已启动，共 " + count + " 条（异步）");
//    }
//}