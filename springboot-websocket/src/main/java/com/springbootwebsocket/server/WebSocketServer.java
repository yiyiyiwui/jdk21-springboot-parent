package com.springbootwebsocket.server;

import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * WebSocket Server - JDK21 (jakarta.websocket 替代 javax.websocket)
 * 连接地址: ws://localhost:8081/ws/{userId}
 */
@Slf4j
@Component
@ServerEndpoint("/ws/{userId}")
public class WebSocketServer {

    private static final AtomicInteger ONLINE_COUNT = new AtomicInteger(0);
    private static final ConcurrentHashMap<String, Session> SESSION_MAP = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, @PathParam("userId") String userId) {
        SESSION_MAP.put(userId, session);
        int count = ONLINE_COUNT.incrementAndGet();
        log.info("【WS-JDK21】用户 {} 连接，在线: {}", userId, count);
        sendToUser(userId, "欢迎连接！当前在线: " + count + " | 服务端: JDK21 + Spring Boot 3");
        broadcastExclude(userId, "用户 " + userId + " 上线了");
    }

    @OnClose
    public void onClose(@PathParam("userId") String userId) {
        SESSION_MAP.remove(userId);
        int count = ONLINE_COUNT.decrementAndGet();
        log.info("【WS-JDK21】用户 {} 断开，在线: {}", userId, count);
        broadcastExclude(userId, "用户 " + userId + " 下线了");
    }

    @OnMessage
    public void onMessage(String message, @PathParam("userId") String userId) {
        log.info("【WS-JDK21】来自 {} 的消息: {}", userId, message);

        // JDK21: 使用 switch 表达式处理消息指令
        String action = message.startsWith("@") ? "private"
                : message.startsWith("/") ? "command"
                : "broadcast";

        switch (action) {
            case "private" -> {
                int idx = message.indexOf(":");
                if (idx > 1) {
                    var target = message.substring(1, idx);
                    var content = message.substring(idx + 1);
                    sendToUser(target, "[私信][%s]: %s".formatted(userId, content));
                }
            }
            case "command" -> handleCommand(userId, message);
            default -> broadcast("[%s][%s]: %s".formatted(userId, LocalDateTime.now(), message));
        }
    }

    @OnError
    public void onError(Throwable error, @PathParam("userId") String userId) {
        log.error("【WS-JDK21】用户 {} 错误: {}", userId, error.getMessage());
    }

    private void handleCommand(String userId, String cmd) {
        // JDK21: switch 表达式
        var reply = switch (cmd) {
            case "/online" -> "当前在线人数: " + ONLINE_COUNT.get();
            case "/help"   -> "命令: /online 在线数 | @userId:msg 私信 | /help 帮助";
            case "/time"   -> "服务器时间: " + LocalDateTime.now();
            default        -> "未知命令: " + cmd;
        };
        sendToUser(userId, "[系统]: " + reply);
    }

    public static void sendToUser(String userId, String message) {
        var session = SESSION_MAP.get(userId);
        if (session != null && session.isOpen()) {
            try {
                session.getBasicRemote().sendText(message);
            } catch (IOException e) {
                log.error("发送给 {} 失败: {}", userId, e.getMessage());
            }
        }
    }

    public static void broadcast(String message) {
        SESSION_MAP.forEach((uid, session) -> {
            if (session.isOpen()) {
                session.getAsyncRemote().sendText(message);
            }
        });
    }

    public static void broadcastExclude(String excludeId, String message) {
        SESSION_MAP.entrySet().stream()
                .filter(e -> !e.getKey().equals(excludeId) && e.getValue().isOpen())
                .forEach(e -> e.getValue().getAsyncRemote().sendText(message));
    }

    public static int getOnlineCount() { return ONLINE_COUNT.get(); }
    public static Set<String> getOnlineUsers() { return SESSION_MAP.keySet(); }
}