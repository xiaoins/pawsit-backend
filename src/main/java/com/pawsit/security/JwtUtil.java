package com.pawsit.security;

import com.pawsit.common.LoginUser;
import com.pawsit.common.enums.UserRole;
import com.pawsit.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expireSeconds;
    private final String issuer;

    public JwtUtil(AppProperties properties) {
        AppProperties.Jwt cfg = properties.getJwt();
        byte[] secret = cfg.getSecret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32) {
            throw new IllegalStateException("app.jwt.secret 长度必须不少于 32 字节");
        }
        this.key = Keys.hmacShaKeyFor(secret);
        this.expireSeconds = cfg.getExpireSeconds();
        this.issuer = cfg.getIssuer();
    }

    public String generate(Long userId, String role, String nickname) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expireSeconds * 1000);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .claim("nickname", nickname)
                .issuer(issuer)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(key)
                .compact();
    }

    public LoginUser parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Long userId = Long.valueOf(claims.getSubject());
        UserRole role = UserRole.from(claims.get("role", String.class));
        return new LoginUser(userId, role, claims.get("nickname", String.class));
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
