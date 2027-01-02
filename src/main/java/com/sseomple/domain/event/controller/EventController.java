package com.sseomple.domain.event.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.event.dto.EventResponses.Entry;
import com.sseomple.domain.event.dto.EventResponses.EventInfo;
import com.sseomple.domain.event.dto.EventResponses.EventReference;
import com.sseomple.domain.event.dto.EventResponses.InvitationInfo;
import com.sseomple.domain.event.entity.EventInvitation.Microphone;
import com.sseomple.domain.event.service.EventAdmissions;
import com.sseomple.global.response.ApiResponse;
import com.sseomple.global.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EventController {

    private final EventAdmissions admissions;

    @GetMapping("/events/current")
    public ApiResponse<EventInfo> current() {
        return ApiResponse.success(admissions.currentOrUpcoming());
    }

    @PostMapping("/invitations/verify")
    public ApiResponse<InvitationInfo> verify(@Valid @RequestBody InvitationRequest request) {
        return ApiResponse.success(admissions.verifyCode(request.code()));
    }

    @PostMapping("/events/current/entry")
    public ApiResponse<EventReference> enter(@AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody InvitationRequest request) {
        return ApiResponse.success(admissions.registerCode(user.userId(), request.code()));
    }

    @GetMapping("/events/current/entry")
    public ApiResponse<Entry> resume(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(admissions.currentEntry(user.userId()));
    }

    @PutMapping("/events/current/entry/microphone")
    public ApiResponse<Entry> microphone(@AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody MicrophoneRequest request) {
        return ApiResponse.success(admissions.recordMicrophone(user.userId(), request.result()));
    }

    public record MicrophoneRequest(@NotNull Microphone result) {
    }

    public record InvitationRequest(@NotBlank @Pattern(regexp = EventAdmissions.CODE_PATTERN) String code) {
    }
}
