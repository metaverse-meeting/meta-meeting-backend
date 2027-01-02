package com.sseomple.domain.report.dto;

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ReportRequests {

    private ReportRequests() {
    }

    public record Report(
            @NotNull @Positive Long targetUserId,
            @NotNull @Pattern(regexp = "PLAZA_CHAT|WHISPER|GROUP|PAIR") String context,
            @NotBlank @Size(max = 64) String contextId,
            @NotBlank @Size(max = 50) String reason,
            @Size(max = 1000) String detail,
            @Size(min = 1, max = 100) List<@NotNull @Valid WhisperMessage> transcript) {
    }

    public record WhisperMessage(
            @NotNull @Positive Long senderId,
            @NotBlank @Size(max = 300) String content,
            @NotNull OffsetDateTime sentAt) {
    }

    public record Inquiry(@NotBlank @Size(max = 2000) String content) {
    }
}
