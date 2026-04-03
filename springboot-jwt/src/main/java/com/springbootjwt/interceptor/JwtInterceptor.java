package com.springbootjwt.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.springbootcommon.util.Result;
import com.springbootjwt.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * JWT 拦截器 - JDK21 (jakarta.servlet)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        var token = extractToken(request);
        if (!StringUtils.hasText(token)) {
            writeError(response, 401, "缺少 Token，请先登录");
            return false;
        }
        if (!jwtUtil.validateToken(token)) {
            writeError(response, 401, "Token 无效或已过期");
            return false;
        }
        // 使用 Optional 安全取值
        jwtUtil.getUserId(token).ifPresent(id -> request.setAttribute("userId", id));
        jwtUtil.getUsername(token).ifPresent(u -> request.setAttribute("username", u));
        jwtUtil.getRole(token).ifPresent(r -> request.setAttribute("role", r));
        return true;
    }

    private String extractToken(HttpServletRequest request) {
        var bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return request.getParameter("token");
    }

    private void writeError(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(code);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
    }
}