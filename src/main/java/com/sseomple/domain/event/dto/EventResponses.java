package com.sseomple.domain.event.dto;

import java.time.OffsetDateTime;
import java.util.List;

public final class EventResponses {

    private EventResponses() {
    }

    public enum Status {
        OPEN, UPCOMING
    }

    public record EventInfo(Long eventId, String name, OffsetDateTime startsAt, OffsetDateTime endsAt,
            Status status, List<String> openCampusKeys) {
    }

    public record EventReference(Long eventId) {
    }
}
