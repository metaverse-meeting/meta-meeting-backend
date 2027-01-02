package com.sseomple.domain.event.dto;

import java.time.OffsetDateTime;
import java.util.List;

import com.sseomple.domain.event.entity.EventInvitation.Microphone;

public final class EventResponses {

    private EventResponses() {
    }

    public enum Status {
        OPEN, UPCOMING, CLOSED
    }

    public record EventInfo(Long eventId, String name, OffsetDateTime startsAt, OffsetDateTime endsAt,
            OffsetDateTime entryClosesAt, Status status, List<String> openCampusKeys) {
    }

    public record InvitationInfo(Long eventId, Status status, long opensInMs) {
    }

    public record Entry(Long eventId, Microphone microphone, boolean canJoinGroup) {
    }

    public record EventReference(Long eventId) {
    }
}
