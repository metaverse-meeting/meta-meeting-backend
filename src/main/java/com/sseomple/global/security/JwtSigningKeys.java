package com.sseomple.global.security;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.core.env.Environment;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;

public final class JwtSigningKeys {

    private JwtSigningKeys() {
    }

    public static SecretKey hs256(String secret, String variableName, Environment environment) {
        if (secret.isBlank()) {
            if (!environment.matchesProfiles("local", "test") || environment.matchesProfiles("dev")) {
                throw new IllegalStateException(variableName + "을 설정해 주세요.");
            }
            return Jwts.SIG.HS256.key().build();
        }
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        if (keyBytes.length < 32) {
            throw new IllegalStateException(variableName + "은 Base64 인코딩 전 32바이트 이상이어야 합니다.");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }
}
