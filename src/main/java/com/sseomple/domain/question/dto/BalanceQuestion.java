package com.sseomple.domain.question.dto;

import java.util.List;

public record BalanceQuestion(long questionId, String title, String optionA, String optionB, List<String> followUps) {

    public BalanceQuestion {
        followUps = List.copyOf(followUps);
    }
}
