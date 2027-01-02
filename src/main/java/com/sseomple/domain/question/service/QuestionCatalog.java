package com.sseomple.domain.question.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.question.dto.BalanceQuestion;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionCatalog {

    private final JdbcTemplate jdbc;

    /** 새 회차에서 고를 수 있는 질문 ID를 반환한다. */
    public List<Long> selectableQuestionIds() {
        return jdbc.queryForList("SELECT id FROM balance_questions WHERE selectable = TRUE ORDER BY id", Long.class);
    }

    public BalanceQuestion getQuestion(long questionId) {
        return jdbc.query("""
                SELECT q.id, q.title, q.option_a, q.option_b, f.prompt
                FROM balance_questions q
                LEFT JOIN balance_question_follow_ups f ON f.question_id = q.id
                WHERE q.id = ?
                ORDER BY f.display_order
                """, this::readQuestion, questionId);
    }

    private BalanceQuestion readQuestion(ResultSet result) throws SQLException {
        if (!result.next()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        long id = result.getLong("id");
        String title = result.getString("title");
        String optionA = result.getString("option_a");
        String optionB = result.getString("option_b");
        List<String> followUps = new ArrayList<>();
        do {
            String prompt = result.getString("prompt");
            if (prompt != null) {
                followUps.add(prompt);
            }
        } while (result.next());

        return new BalanceQuestion(id, title, optionA, optionB, followUps);
    }
}
