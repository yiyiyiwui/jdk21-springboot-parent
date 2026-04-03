package com.springbootjwt.controller;

import com.springbootcommon.util.Result;
import com.springbootjwt.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * JWT 认证 Controller - JDK21
 * 使用 record 作为请求体 DTO
 */
@Tag(name = "JWT 认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtUtil jwtUtil;

    /**
     * JDK21: record 作为内部请求DTO，自动生成构造器和getter
     */
    public record LoginRequest(String username, String password) {}

    @Operation(summary = "登录获取Token")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginRequest request) {
        if (!"admin".equals(request.username()) || !"123456".equals(request.password())) {
            return Result.error(401, "用户名或密码错误");
        }
        var token = jwtUtil.generateToken(1001L, request.username(), "ADMIN");
        return Result.success(Map.of(
                "token", token,
                "tokenType", "Bearer",
                "expireIn", 86400,
                "username", request.username()
        ));
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest request) {
        return Result.success(Map.of(
                "userId",   request.getAttribute("userId"),
                "username", request.getAttribute("username"),
                "role",     request.getAttribute("role")
        ));
    }

    @Operation(summary = "刷新Token")
    @PostMapping("/refresh")
    public Result<Map<String, Object>> refresh(@RequestHeader("Authorization") String authHeader) {
        var oldToken = authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
        if (!jwtUtil.validateToken(oldToken)) {
            return Result.error(401, "Token无效，无法刷新");
        }
        // JDK21: Optional 链式操作
        var userId   = jwtUtil.getUserId(oldToken).orElse(0L);
        var username = jwtUtil.getUsername(oldToken).orElse("");
        var role     = jwtUtil.getRole(oldToken).orElse("USER");
        var newToken = jwtUtil.generateToken(userId, username, role);
        return Result.success(Map.of("token", newToken, "tokenType", "Bearer"));
    }
}