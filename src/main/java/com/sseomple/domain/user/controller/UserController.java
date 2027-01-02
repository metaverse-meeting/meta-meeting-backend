package com.sseomple.domain.user.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.user.dto.UserRequests;
import com.sseomple.domain.user.dto.UserRequests.ProfileUpdate;
import com.sseomple.domain.user.dto.UserResponses.MyInfo;
import com.sseomple.domain.user.dto.UserResponses.NicknameAvailability;
import com.sseomple.domain.user.service.UserAccounts;
import com.sseomple.global.response.ApiResponse;
import com.sseomple.global.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserAccounts users;

    @GetMapping("/nickname-check")
    public ApiResponse<NicknameAvailability> nicknameCheck(
            @RequestParam @Pattern(regexp = UserRequests.EVENT_NICKNAME) String nickname,
            @RequestParam(required = false) Long eventId) {
        return ApiResponse.success(new NicknameAvailability(users.nicknameAvailable(nickname, eventId)));
    }

    @GetMapping("/me")
    public ApiResponse<MyInfo> me(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(users.myInfo(user.userId()));
    }

    @PatchMapping("/me")
    public ApiResponse<MyInfo> update(@AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody ProfileUpdate request) {
        return ApiResponse.success(users.updateProfile(user.userId(), request));
    }

    @DeleteMapping("/me")
    public ApiResponse<Void> withdraw(@AuthenticationPrincipal UserPrincipal user) {
        users.withdraw(user.userId());
        return ApiResponse.success(null);
    }
}
