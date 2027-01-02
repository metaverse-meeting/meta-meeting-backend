package com.sseomple.domain.report.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.report.dto.ReportRequests.Inquiry;
import com.sseomple.domain.report.dto.ReportRequests.Report;
import com.sseomple.domain.report.service.ReportIntake;
import com.sseomple.global.response.ApiResponse;
import com.sseomple.global.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReportController {

    private final ReportIntake intake;

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReportReceipt> report(@AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody Report request) {
        return ApiResponse.success(new ReportReceipt(intake.report(user.userId(), request)));
    }

    @PostMapping("/inquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InquiryReceipt> inquire(@AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody Inquiry request) {
        return ApiResponse.success(new InquiryReceipt(intake.inquire(user.userId(), request.content())));
    }

    public record ReportReceipt(long reportId) {
    }

    public record InquiryReceipt(long inquiryId) {
    }
}
