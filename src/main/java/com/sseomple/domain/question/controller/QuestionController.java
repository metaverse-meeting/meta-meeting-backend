package com.sseomple.domain.question.controller;

import jakarta.validation.constraints.Positive;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.question.dto.BalanceQuestion;
import com.sseomple.domain.question.service.QuestionCatalog;
import com.sseomple.global.response.ApiResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionCatalog questions;

    @GetMapping("/{questionId}")
    public ApiResponse<BalanceQuestion> getQuestion(@PathVariable @Positive long questionId) {
        return ApiResponse.success(questions.getQuestion(questionId));
    }
}
