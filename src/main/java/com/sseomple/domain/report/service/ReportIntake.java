package com.sseomple.domain.report.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.report.dto.ReportRequests.Report;
import com.sseomple.domain.report.dto.ReportRequests.WhisperMessage;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportIntake {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final JdbcClient jdbc;
    private final JdbcTemplate batch;

    @Transactional
    public long report(long reporterId, Report request) {
        if (request.targetUserId() == reporterId || "WHISPER".equals(request.context()) != (request.transcript() != null)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        var keys = new GeneratedKeyHolder();
        int inserted = jdbc.sql("""
                INSERT INTO reports (reporter_id, target_user_id, context_type, context_id, reason, detail, created_at)
                SELECT reporter.id, target.id, ?, ?, ?, ?, ?
                FROM users reporter JOIN users target ON target.id = ?
                WHERE reporter.id = ?
                """)
                .params(request.context(), request.contextId().strip(), request.reason().strip(), request.detail(),
                        LocalDateTime.now(KOREA), request.targetUserId(), reporterId)
                .update(keys);
        if (inserted == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        long reportId = keys.getKey().longValue();
        if (request.transcript() != null) {
            saveTranscript(reportId, reporterId, request.targetUserId(), request.transcript());
        }
        return reportId;
    }

    private void saveTranscript(long reportId, long reporterId, long targetId, List<WhisperMessage> transcript) {
        List<Object[]> messages = new ArrayList<>(transcript.size());
        for (WhisperMessage message : transcript) {
            long senderId = message.senderId();
            if (senderId != reporterId && senderId != targetId) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            LocalDateTime sentAt = message.sentAt().atZoneSameInstant(KOREA).toLocalDateTime();
            if (sentAt.getYear() < 1000 || sentAt.getYear() > 9999) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            messages.add(new Object[] { reportId, messages.size(), senderId, message.content(), sentAt });
        }
        batch.batchUpdate("""
                INSERT INTO report_whisper_messages (report_id, message_order, sender_id, content, sent_at)
                VALUES (?, ?, ?, ?, ?)
                """, messages);
    }

    @Transactional
    public long inquire(long userId, String content) {
        var keys = new GeneratedKeyHolder();
        int inserted = jdbc.sql("""
                INSERT INTO inquiries (user_id, content, created_at)
                SELECT id, ?, ? FROM users WHERE id = ?
                """)
                .params(content.strip(), LocalDateTime.now(KOREA), userId)
                .update(keys);
        if (inserted == 0) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        return keys.getKey().longValue();
    }
}
