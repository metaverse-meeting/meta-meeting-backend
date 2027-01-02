package com.sseomple.domain.user.controller;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.user.repository.EmailCodeStore;
import com.sseomple.domain.user.service.EmailVerificationService;
import com.sseomple.domain.user.service.EmailVerificationService.School;
import com.sseomple.domain.user.service.EmailVerificationService.Verified;
import com.sseomple.global.response.ApiResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth/email")
@RequiredArgsConstructor
public class EmailVerificationController {

    private final EmailVerificationService verification;

    @GetMapping("/schools")
    public ApiResponse<List<School>> schools(@RequestParam @NotBlank @Size(max = 100) String query) {
        return ApiResponse.success(verification.schools(query));
    }

    @PostMapping("/code")
    public ApiResponse<CodeResponse> sendCode(@Valid @RequestBody CodeRequest request) {
        verification.sendCode(request.email(), request.school());
        return ApiResponse.success(new CodeResponse(EmailCodeStore.CODE_TTL.toSeconds(),
                EmailCodeStore.CODE_TTL.toMillis(), EmailCodeStore.RESEND_DELAY.toMillis()));
    }

    @PostMapping("/verify")
    public ApiResponse<Verified> verifyCode(@Valid @RequestBody VerifyRequest request) {
        return ApiResponse.success(verification.verifyCode(request.email(), request.code()));
    }

    public record CodeRequest(@NotBlank @Email @Size(max = 254) String email,
            @Size(max = 100) String school) {
    }

    public record VerifyRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code) {
    }

    public record CodeResponse(long expiresIn, long expiresInMs, long resendInMs) {
    }
}
