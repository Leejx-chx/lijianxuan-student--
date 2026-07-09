package com.scm.auth.security;

import com.scm.auth.dto.JwtUserClaims;
import com.scm.auth.entity.SysUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Service
public class JwtTokenService {

    private final SecretKey secretKey;
    private final long expireMinutes;

    public JwtTokenService(@Value("${scm.jwt.secret}") String secret,
                           @Value("${scm.jwt.expire-minutes:120}") long expireMinutes) {
        this.secretKey = buildSecretKey(secret);
        this.expireMinutes = expireMinutes;
    }

    public String generateToken(SysUser user) {
        Instant now = Instant.now();
        Instant expireAt = now.plus(expireMinutes, ChronoUnit.MINUTES);

        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .claim("role", RoleCodeNormalizer.normalize(user.getUserType()))
                .claim("supplierId", user.getSupplierId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expireAt))
                .signWith(secretKey)
                .compact();
    }

    public JwtUserClaims parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long supplierId = null;
        Object supplierIdValue = claims.get("supplierId");
        if (supplierIdValue instanceof Number number) {
            supplierId = number.longValue();
        } else if (supplierIdValue instanceof String str && !str.isBlank()) {
            supplierId = Long.valueOf(str);
        }

        return new JwtUserClaims(
                Long.valueOf(claims.getSubject()),
                claims.get("username", String.class),
                RoleCodeNormalizer.normalize(claims.get("role", String.class)),
                supplierId
        );
    }

    private SecretKey buildSecretKey(String secret) {
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(secret);
        } catch (RuntimeException ex) {
            // 密钥非合法 Base64（如默认值含连字符）时，jjwt 抛 DecodingException（RuntimeException 子类，
            // 非 IllegalArgumentException），这里放宽捕获范围以正确降级为按 UTF-8 字节处理，避免启动失败。
            bytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(bytes, 0, padded, 0, Math.min(bytes.length, padded.length));
            for (int i = bytes.length; i < padded.length; i++) {
                padded[i] = (byte) ('a' + (i % 26));
            }
            bytes = padded;
        }
        return Keys.hmacShaKeyFor(bytes);
    }
}
