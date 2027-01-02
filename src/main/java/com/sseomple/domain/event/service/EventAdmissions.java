package com.sseomple.domain.event.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.event.dto.EventResponses.Entry;
import com.sseomple.domain.event.dto.EventResponses.EventInfo;
import com.sseomple.domain.event.dto.EventResponses.InvitationInfo;
import com.sseomple.domain.event.dto.EventResponses.EventReference;
import com.sseomple.domain.event.dto.EventResponses.Status;
import com.sseomple.domain.event.entity.Event;
import com.sseomple.domain.event.entity.EventInvitation;
import com.sseomple.domain.event.entity.EventInvitation.Microphone;
import com.sseomple.domain.event.repository.EventInvitationRepository;
import com.sseomple.domain.event.repository.EventRepository;
import com.sseomple.domain.user.repository.UserRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventAdmissions {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    public static final String CODE_PATTERN = "[A-Za-z0-9]{6,32}";

    private final EventRepository events;
    private final UserRepository users;
    private final EventInvitationRepository invitations;

    @Transactional(readOnly = true)
    public EventInfo currentOrUpcoming() {
        LocalDateTime now = LocalDateTime.now(SEOUL);
        return openAt(now).map(event -> info(event, status(event, now)))
                .or(() -> events.findFirstByStartsAtGreaterThanOrderByStartsAtAscIdAsc(now)
                        .map(event -> info(event, Status.UPCOMING)))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public InvitationInfo verifyCode(String code) {
        EventInvitation invitation = invitations.findById(codeHash(code))
                .filter(candidate -> !candidate.isRegistered())
                .orElseThrow(EventAdmissions::invalidCode);
        Event event = events.findById(invitation.getEventId()).orElseThrow(EventAdmissions::invalidCode);
        LocalDateTime now = LocalDateTime.now(SEOUL);
        if (!now.isBefore(event.getEndsAt())) {
            throw invalidCode();
        }
        return new InvitationInfo(event.getId(), status(event, now),
                Math.max(0, Duration.between(now, event.getStartsAt()).toMillis()));
    }

    @Transactional
    public EventReference registerCode(Long userId, String code) {
        var user = users.findLockedById(userId).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));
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
        if (invitation.isRegistered() || invitations.findByEventIdAndRegisteredUserId(event.getId(), userId).isPresent()) {
            throw invalidCode();
        }
        requireNewMeeting(event, now);
        invitation.register(userId, user.getNickname(), now);
        flushInvitation();
        return new EventReference(event.getId());
    }

    private void flushInvitation() {
        try {
            invitations.flush();
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException conflict && conflict.getConstraintName() != null) {
                if (conflict.getConstraintName().endsWith("uk_event_invitation_account")) {
                    throw invalidCode();
                }
                if (conflict.getConstraintName().endsWith("uk_event_nickname")) {
                    throw new BusinessException(ErrorCode.NICKNAME_DUPLICATED);
                }
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public boolean nicknameAvailable(Long eventId, String nickname) {
        return !invitations.existsByEventIdAndNickname(eventId, nickname);
    }

    @Transactional
    public void clearProfile(Long userId) {
        invitations.clearProfile(userId);
    }

    @Transactional
    public void renameCurrent(Long userId, String nickname) {
        openAt(LocalDateTime.now(SEOUL))
                .flatMap(event -> invitations.findByEventIdAndRegisteredUserId(event.getId(), userId))
                .ifPresent(invitation -> {
                    invitation.rename(nickname);
                    flushInvitation();
                });
    }

    @Transactional(readOnly = true)
    public Entry currentEntry(Long userId) {
        var now = LocalDateTime.now(SEOUL);
        Event event = requireOpenEvent(now);
        return entry(event, membership(event, userId), now);
    }

    @Transactional
    public Entry recordMicrophone(Long userId, Microphone result) {
        var now = LocalDateTime.now(SEOUL);
        Event event = requireOpenEvent(now);
        EventInvitation invitation = membership(event, userId);
        invitation.recordMicrophone(result);
        return entry(event, invitation, now);
    }

    private static Entry entry(Event event, EventInvitation invitation, LocalDateTime now) {
        return new Entry(event.getId(), invitation.getMicrophone(),
                invitation.getMicrophone() == Microphone.READY && now.isBefore(event.entryDeadline()));
    }

    @Transactional(readOnly = true)
    public Long requireSpaceEntry(Long userId, String spaceKey) {
        Event event = requireOpenEvent(LocalDateTime.now(SEOUL));
        membership(event, userId);
        if (!event.isSpaceOpen(spaceKey)) {
            throw new BusinessException(ErrorCode.CAMPUS_NOT_AVAILABLE);
        }
        return event.getId();
    }

    @Transactional(readOnly = true)
    public Long requireGroupEntry(Long userId, String campusKey) {
        var now = LocalDateTime.now(SEOUL);
        Event event = requireOpenEvent(now);
        EventInvitation invitation = membership(event, userId);
        requireNewMeeting(event, now);
        if (!event.getOpenCampusKeys().contains(campusKey)) {
            throw new BusinessException(ErrorCode.CAMPUS_NOT_AVAILABLE);
        }
        if (invitation.getMicrophone() != Microphone.READY) {
            throw new BusinessException(ErrorCode.MICROPHONE_REQUIRED);
        }
        return event.getId();
    }

    private EventInvitation membership(Event event, Long userId) {
        return invitations.findByEventIdAndRegisteredUserId(event.getId(), userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_INVITED));
    }

    private static void requireNewMeeting(Event event, LocalDateTime now) {
        if (!now.isBefore(event.entryDeadline())) {
            throw new BusinessException(ErrorCode.ENTRY_CLOSED);
        }
    }

    private static Status status(Event event, LocalDateTime now) {
        if (now.isBefore(event.getStartsAt())) {
            return Status.UPCOMING;
        }
        return now.isBefore(event.entryDeadline()) ? Status.OPEN : Status.CLOSED;
    }

    private Event requireOpenEvent(LocalDateTime now) {
        return openAt(now).orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_OPEN));
    }

    private Optional<Event> openAt(LocalDateTime now) {
        return events.findFirstByStartsAtLessThanEqualAndEndsAtGreaterThanOrderByStartsAtDescIdDesc(now, now);
    }

    private static EventInfo info(Event event, Status status) {
        return new EventInfo(event.getId(), event.getName(), event.getStartsAt().atZone(SEOUL).toOffsetDateTime(),
                event.getEndsAt().atZone(SEOUL).toOffsetDateTime(),
                event.entryDeadline().atZone(SEOUL).toOffsetDateTime(), status,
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
