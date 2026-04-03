package com.springbootwebsocket.controller;


import com.springbootcommon.util.Result;
import com.springbootwebsocket.server.WebSocketServer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

/**
 * WebSocket REST 管理接口 - JDK21
 */
@Tag(name = "WebSocket 管理")
@RestController
@RequestMapping("/websocket")
public class WebSocketController {

    @Operation(summary = "获取在线人数")
    @GetMapping("/online-count")
    public Result<Integer> onlineCount() {
        return Result.success(WebSocketServer.getOnlineCount());
    }

    @Operation(summary = "获取在线用户列表")
    @GetMapping("/online-users")
    public Result<Set<String>> onlineUsers() {
        return Result.success(WebSocketServer.getOnlineUsers());
    }

    @Operation(summary = "推送消息给指定用户")
    @PostMapping("/send/{userId}")
    public Result<String> sendToUser(@PathVariable String userId, @RequestParam String message) {
        WebSocketServer.sendToUser(userId, "[系统推送]: " + message);
        return Result.success("消息已推送给 " + userId);
    }

    @Operation(summary = "广播消息")
    @PostMapping("/broadcast")
    public Result<String> broadcast(@RequestParam String message) {
        WebSocketServer.broadcast("[系统广播]: " + message);
        return Result.success("广播完成，在线人数: " + WebSocketServer.getOnlineCount());
    }
}