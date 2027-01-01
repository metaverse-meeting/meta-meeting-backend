package com.sseomple.domain.event.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.event.dto.EventResponses.EventInfo;
import com.sseomple.domain.event.dto.EventResponses.EventReference;
import com.sseomple.domain.event.dto.EventResponses.Status;
import com.sseomple.domain.event.entity.Event;
import com.sseomple.domain.event.entity.EventInvitation;
import com.sseomple.domain.event.repository.EventInvitationRepository;
import com.sseomple.domain.event.repository.EventRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventAdmissions {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final EventRepository events;
    private final EventInvitationRepository invitations;

    @Transactional(readOnly = true)
    public EventInfo currentOrUpcoming() {
        LocalDateTime now = LocalDateTime.now(SEOUL);
        return openAt(now).map(event -> info(event, Status.OPEN))
                .or(() -> events.findFirstByStartsAtGreaterThanOrderByStartsAtAscIdAsc(now)
                        .map(event -> info(event, Status.UPCOMING)))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public EventReference verifyCode(String code) {
        EventInvitation invitation = invitations.findById(codeHash(code))
                .filter(candidate -> !candidate.isRegistered())
                .orElseThrow(EventAdmissions::invalidCode);
        Event event = events.findById(invitation.getEventId()).orElseThrow(EventAdmissions::invalidCode);
        if (!LocalDateTime.now(SEOUL).isBefore(event.getEndsAt())) {
            throw invalidCode();
        }
        return new EventReference(event.getId());
    }

    @Transactional
    public EventReference registerCode(Long userId, String code) {
        Event event = requireOpenEvent(LocalDateTime.now(SEOUL));
        EventInvitation invitation = invitations.findForRegistration(codeHash(code))
                .filter(candidate -> event.getId().equals(candidate.getEventId()))
                .orElseThrow(EventAdmissions::invalidCode);

        LocalDateTime now = LocalDateTime.now(SEOUL);
        if (!event.isOpenAt(now)) {
            throw new BusinessException(ErrorCode.EVENT_NOT_OPEN);
        }
        if (userId.equals(invitation.getRegisteredUserId())) {
            return new EventReference(event.getId());
        }
        if (invitation.isRegistered() || invitations.existsByEventIdAndRegisteredUserId(event.getId(), userId)) {
            throw invalidCode();
        }
        invitation.register(userId, now);
        try {
            invitations.flush();
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException conflict
                    && conflict.getConstraintName() != null
                    && conflict.getConstraintName().endsWith("uk_event_invitation_account")) {
                throw invalidCode();
            }
            throw e;
        }
        return new EventReference(event.getId());
    }

    @Transactional(readOnly = true)
    public void requireSpaceEntry(Long userId, String spaceKey) {
        Event event = requireOpenEvent(LocalDateTime.now(SEOUL));
        if (!invitations.existsByEventIdAndRegisteredUserId(event.getId(), userId)) {
            throw new BusinessException(ErrorCode.NOT_INVITED);
        }
        if (!event.isSpaceOpen(spaceKey)) {
            throw new BusinessException(ErrorCode.CAMPUS_NOT_AVAILABLE);
        }
    }

    private Event requireOpenEvent(LocalDateTime now) {
        return openAt(now).orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_OPEN));
    }

    private Optional<Event> openAt(LocalDateTime now) {
        return events.findFirstByStartsAtLessThanEqualAndEndsAtGreaterThanOrderByStartsAtDescIdDesc(now, now);
    }

    private static EventInfo info(Event event, Status status) {
        return new EventInfo(event.getId(), event.getName(), event.getStartsAt().atZone(SEOUL).toOffsetDateTime(),
                event.getEndsAt().atZone(SEOUL).toOffsetDateTime(), status,
                event.getOpenCampusKeys().stream().sorted().toList());
    }

    private static BusinessException invalidCode() {
        return new BusinessException(ErrorCode.INVALID_INVITE_CODE);
    }

    private static String codeHash(String code) {
        try {
            byte[] bytes = code.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("초대 코드 해시를 만들 수 없습니다.", e);
        }
    }
}
