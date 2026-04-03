package com.springbootjwt.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

/**
 * JWT 工具类 - JDK21 使用 Instant / Optional / sealed class 错误类型
 */
@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 Token - JDK21: Instant 替代 Date
     */
    public String generateToken(Long userId, String username, String role) {
        var now = Instant.now();
        return Jwts.builder()
                .claims(Map.of("userId", userId, "username", username, "role", role))
                .subject(username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofMillis(expiration))))
                .signWith(getKey(), Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 解析 Token - 返回 Optional 避免 NPE
     */
    public Optional<Claims> parseToken(String token) {
        try {
            var claims = Jwts.parser()
                    .verifyWith(getKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(claims);
        } catch (ExpiredJwtException e) {
            log.warn("Token 已过期");
        } catch (JwtException e) {
            log.warn("Token 无效: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public boolean validateToken(String token) {
        return parseToken(token).isPresent();
    }

    public Optional<Long> getUserId(String token) {
        return parseToken(token).map(c -> c.get("userId", Long.class));
    }

    public Optional<String> getUsername(String token) {
        return parseToken(token).map(Claims::getSubject);
    }

    public Optional<String> getRole(String token) {
        return parseToken(token).map(c -> c.get("role", String.class));
    }

    public boolean isNearExpiry(String token) {
        return parseToken(token)
                .map(c -> c.getExpiration().toInstant().minus(Duration.ofHours(1)).isBefore(Instant.now()))
                .orElse(true);
    }
}