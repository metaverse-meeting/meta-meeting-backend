package com.sseomple.domain.connection.dto;

import java.time.OffsetDateTime;

public record ConnectionView(String nickname, String avatarCode, String instagramId, OffsetDateTime expiresAt) {
}
