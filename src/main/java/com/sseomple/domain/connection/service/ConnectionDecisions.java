package com.sseomple.domain.connection.service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.connection.dto.ConnectionView;
import com.sseomple.domain.connection.entity.ConnectionDecision;
import com.sseomple.domain.connection.repository.ConnectionDecisionRepository;
import com.sseomple.domain.connection.repository.ConnectionRecords;
import com.sseomple.domain.event.repository.EventRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ConnectionDecisions implements ConnectionStarter {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final int DECISION_SECONDS = 60;
    private static final Pattern INSTAGRAM_ID = Pattern.compile("@?([A-Za-z0-9_.]{1,30})");

    private final ConnectionDecisionRepository decisions;
    private final ConnectionRecords records;
    private final EventRepository events;
    private final ApplicationEventPublisher notifications;

    @Override
    @Transactional
    public OffsetDateTime startDecision(long pairId, long eventId, long userId, long otherUserId) {
        if (pairId <= 0 || eventId <= 0 || userId <= 0 || otherUserId <= 0 || userId == otherUserId) {
            throw new IllegalArgumentException("연결 의사 확인에는 유효한 대화와 서로 다른 두 참가자가 필요합니다.");
        }
        LocalDateTime now = LocalDateTime.now(KOREA);
        requireBefore(now, viewEndsAt(eventId));
        long firstUserId = Math.min(userId, otherUserId);
        long secondUserId = Math.max(userId, otherUserId);
        records.open(pairId, eventId, firstUserId, secondUserId, now.plusSeconds(DECISION_SECONDS));
        ConnectionDecision decision = requireDecision(pairId);
        if (decision.getEventId() != eventId || decision.getFirstUserId() != firstUserId
                || decision.getSecondUserId() != secondUserId) {
            throw new IllegalStateException("이미 생성한 연결 의사 확인의 이벤트나 참가자를 변경할 수 없습니다.");
        }
        return decision.getDecisionEndsAt().atZone(KOREA).toOffsetDateTime();
    }

    @Transactional
    public void submit(long pairId, long userId, boolean accepted, String instagramId) {
        String handle = normalizeInstagramId(accepted, instagramId);
        ConnectionDecision decision = requireDecision(pairId);
        if (!decision.includes(userId)) {
            throw new BusinessException(ErrorCode.NOT_SESSION_MEMBER);
        }
        if (decision.isClosed() || decision.hasSubmitted(userId)) {
            throw new BusinessException(ErrorCode.STAGE_CLOSED);
        }

        LocalDateTime now = LocalDateTime.now(KOREA);
        LocalDateTime viewEndsAt = viewEndsAt(decision.getEventId());
        requireBefore(now, decision.getDecisionEndsAt());
        requireBefore(now, viewEndsAt);
        decision.submit(userId, accepted, handle);

        if (decision.hasBothSubmissions()) {
            boolean connected = decision.bothAccepted();
            decision.close(connected);
            if (connected) {
                OffsetDateTime expiresAt = viewEndsAt.atZone(KOREA).toOffsetDateTime();
                notifyConnected(decision.getFirstUserId(), decision.getSecondInstagramId(), expiresAt);
                notifyConnected(decision.getSecondUserId(), decision.getFirstInstagramId(), expiresAt);
            } else {
                notifyClosed(decision);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<ConnectionView> visibleConnections(long userId) {
        return records.findVisible(userId, LocalDateTime.now(KOREA));
    }

    @Transactional
    public void expire(long pairId) {
        LocalDateTime now = LocalDateTime.now(KOREA);
        decisions.findForUpdate(pairId)
                .filter(decision -> !decision.isClosed() && !now.isBefore(decision.getDecisionEndsAt()))
                .ifPresent(decision -> {
                    decision.close(false);
                    notifyClosed(decision);
                });
    }

    private ConnectionDecision requireDecision(long pairId) {
        return decisions.findForUpdate(pairId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private LocalDateTime viewEndsAt(long eventId) {
        return events.findById(eventId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND))
                .getEndsAt().plusHours(ConnectionDecision.VIEW_HOURS);
    }

    private static void requireBefore(LocalDateTime now, LocalDateTime deadline) {
        if (!now.isBefore(deadline)) {
            throw new BusinessException(ErrorCode.STAGE_CLOSED);
        }
    }

    private static String normalizeInstagramId(boolean accepted, String instagramId) {
        if (!accepted && instagramId == null) {
            return null;
        }
        if (accepted && instagramId != null) {
            var handle = INSTAGRAM_ID.matcher(instagramId.strip());
            if (handle.matches()) {
                return handle.group(1);
            }
        }
        throw new BusinessException(ErrorCode.INVALID_INPUT);
    }

    private void notifyConnected(long recipientId, String instagramId, OffsetDateTime expiresAt) {
        notifications.publishEvent(new ConnectionResult(recipientId,
                Map.of("connected", true, "instagramId", instagramId, "expiresAt", expiresAt)));
    }

    private void notifyClosed(ConnectionDecision decision) {
        var payload = Map.of("connected", false);
        notifications.publishEvent(new ConnectionResult(decision.getFirstUserId(), payload));
        notifications.publishEvent(new ConnectionResult(decision.getSecondUserId(), payload));
    }
}
