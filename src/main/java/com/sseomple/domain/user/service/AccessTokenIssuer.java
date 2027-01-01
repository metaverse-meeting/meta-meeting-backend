package com.sseomple.domain.user.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.sseomple.global.security.JwtSigningKeys;
import com.sseomple.global.security.UserPrincipal;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;

@Component
public class AccessTokenIssuer {

    private static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    private final SecretKey key;
    private final JwtParser parser;

    public AccessTokenIssuer(@Value("${app.authentication.access-token-secret:}") String secret,
            Environment environment) {
        key = JwtSigningKeys.hs256(secret, "ACCESS_TOKEN_SECRET", environment);
        parser = Jwts.parser().verifyWith(key).requireIssuer("sseomple").require("purpose", "access").build();
    }

    public String issue(UserPrincipal principal, Instant now) {
        return Jwts.builder()
                .issuer("sseomple")
                .subject(principal.getName())
                .id(UUID.randomUUID().toString())
                .claim("purpose", "access")
                .claim("sessionId", principal.sessionId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ACCESS_TTL)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public Optional<UserPrincipal> read(String token) {
        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            long userId = Long.parseLong(claims.getSubject());
            String sessionId = claims.get("sessionId", String.class);
            if (userId <= 0 || sessionId == null || claims.getExpiration() == null) {
                return Optional.empty();
            }
            return Optional.of(new UserPrincipal(userId, UUID.fromString(sessionId).toString()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
