package com.sseomple.domain.user.repository;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class EmailCodeStore {

    public static final Duration CODE_TTL = Duration.ofMinutes(5);
    public static final Duration RESEND_DELAY = Duration.ofSeconds(60);
    private static final int MAX_WRONG_CODES = 5;

    private static final RedisScript<Boolean> SAVE = RedisScript.of("""
            if not redis.call('SET', KEYS[2], ARGV[1], 'NX', 'EX', ARGV[2]) then
                return false
            end
            redis.call('HSET', KEYS[1], 'requestId', ARGV[1], 'codeHash', ARGV[3], 'attempts', 0, 'school', ARGV[5])
            redis.call('EXPIRE', KEYS[1], ARGV[4])
            return true
            """, Boolean.class);

    private static final RedisScript<String> VERIFY = RedisScript.of("""
            local stored = redis.call('HGET', KEYS[1], 'codeHash')
            if not stored then
                return 'EXPIRED'
            end
            if stored == ARGV[1] then
                local school = redis.call('HGET', KEYS[1], 'school') or ''
                redis.call('DEL', KEYS[1])
                return 'OK:' .. school
            end
            if redis.call('HINCRBY', KEYS[1], 'attempts', 1) >= tonumber(ARGV[2]) then
                redis.call('DEL', KEYS[1])
                return 'EXHAUSTED'
            end
            return 'INVALID'
            """, String.class);

    private static final RedisScript<Long> CANCEL = RedisScript.of("""
            if redis.call('HGET', KEYS[1], 'requestId') == ARGV[1] then
                redis.call('DEL', KEYS[1])
            end
            if redis.call('GET', KEYS[2]) == ARGV[1] then
                redis.call('DEL', KEYS[2])
            end
            return 0
            """, Long.class);

    private final StringRedisTemplate redis;

    public boolean save(String email, UUID requestId, String codeHash, String school) {
        return Boolean.TRUE.equals(redis.execute(SAVE, keys(email), requestId.toString(),
                Long.toString(RESEND_DELAY.toSeconds()), codeHash, Long.toString(CODE_TTL.toSeconds()), school));
    }

    public String verifyAndConsume(String email, String codeHash) {
        String result = redis.execute(VERIFY, List.of(keys(email).getFirst()), codeHash,
                Integer.toString(MAX_WRONG_CODES));
        if (result != null && result.startsWith("OK:")) {
            return result.substring(3);
        }
        if ("EXHAUSTED".equals(result)) {
            throw new BusinessException(ErrorCode.EMAIL_CODE_EXHAUSTED);
        }
        if ("EXPIRED".equals(result)) {
            throw new BusinessException(ErrorCode.EMAIL_CODE_EXPIRED);
        }
        throw new BusinessException(ErrorCode.INVALID_VERIFICATION_CODE);
    }

    public void cancel(String email, UUID requestId) {
        redis.execute(CANCEL, keys(email), requestId.toString());
    }

    private static List<String> keys(String email) {
        String recipient = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(email.getBytes(StandardCharsets.UTF_8));
        // 같은 주소의 인증번호와 재발송 제한을 Redis Cluster에서도 한 번에 처리한다.
        String prefix = "signup:email:{" + recipient + "}:";
        return List.of(prefix + "code", prefix + "resend");
    }
}
