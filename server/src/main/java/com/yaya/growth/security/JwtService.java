package com.yaya.growth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtService {

    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";
    public static final String SCOPE_ADMIN = "ADMIN";

    private final SecretKey key;
    private final long accessTtlSeconds;
    private final long refreshTtlSeconds;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-ttl-seconds}") long accessTtlSeconds,
                      @Value("${app.jwt.refresh-ttl-seconds}") long refreshTtlSeconds) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTtlSeconds = accessTtlSeconds;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    public TokenPair issue(long userId, String openid) {
        Date now = new Date();
        String access = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("openid", openid)
                .claim("typ", TYPE_ACCESS)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + accessTtlSeconds * 1000))
                .signWith(key)
                .compact();
        String refresh = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("typ", TYPE_REFRESH)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + refreshTtlSeconds * 1000))
                .signWith(key)
                .compact();
        return new TokenPair(access, refresh, accessTtlSeconds);
    }

    /** 管理端访问令牌：scope=ADMIN，附带角色用于接口鉴权。 */
    public TokenPair issueAdmin(long adminId, String username, String role) {
        Date now = new Date();
        String access = Jwts.builder()
                .subject(String.valueOf(adminId))
                .claim("typ", TYPE_ACCESS)
                .claim("scope", SCOPE_ADMIN)
                .claim("username", username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + accessTtlSeconds * 1000))
                .signWith(key)
                .compact();
        return new TokenPair(access, null, accessTtlSeconds);
    }

    public Claims parse(String token) throws JwtException {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public record TokenPair(String accessToken, String refreshToken, long expiresIn) {
    }
}
