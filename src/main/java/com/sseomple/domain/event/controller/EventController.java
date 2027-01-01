package com.sseomple.domain.event.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.event.dto.EventResponses.EventInfo;
import com.sseomple.domain.event.dto.EventResponses.EventReference;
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
    public ApiResponse<EventReference> verify(@Valid @RequestBody InvitationRequest request) {
        return ApiResponse.success(admissions.verifyCode(request.code()));
    }

    @PostMapping("/events/current/entry")
    public ApiResponse<EventReference> enter(@AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody InvitationRequest request) {
        return ApiResponse.success(admissions.registerCode(user.userId(), request.code()));
    }

    public record InvitationRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9]{8,32}") String code) {
    }
}
