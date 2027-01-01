CREATE TABLE balance_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    option_a VARCHAR(200) NOT NULL,
    option_b VARCHAR(200) NOT NULL,
    selectable BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    INDEX idx_balance_questions_selectable (selectable, id),
    CONSTRAINT ck_balance_questions_text CHECK (
        CHAR_LENGTH(TRIM(title)) > 0 AND CHAR_LENGTH(TRIM(option_a)) > 0 AND CHAR_LENGTH(TRIM(option_b)) > 0
    )
);

CREATE TABLE balance_question_follow_ups (
    question_id BIGINT NOT NULL,
    display_order SMALLINT NOT NULL,
    prompt VARCHAR(300) NOT NULL,
    PRIMARY KEY (question_id, display_order),
    CONSTRAINT fk_balance_question_follow_ups_question
        FOREIGN KEY (question_id) REFERENCES balance_questions (id) ON DELETE CASCADE,
    CONSTRAINT ck_balance_question_follow_ups_order CHECK (display_order > 0),
    CONSTRAINT ck_balance_question_follow_ups_prompt CHECK (CHAR_LENGTH(TRIM(prompt)) > 0)
);

INSERT INTO balance_questions (id, title, option_a, option_b) VALUES
    (21, '친구와 함께 여행을 간다면?', '맛집과 관광지를 미리 찾아 알차게 여행하기', '그날 기분에 따라 새로운 곳을 발견하기'),
    (22, '약속이 없는 토요일을 보낸다면?', '집에서 좋아하는 콘텐츠 보며 쉬기', '동네의 처음 가보는 곳에 들르기'),
    (23, '새로 친해진 사람과 연락한다면?', '틈틈이 짧은 메시지 주고받기', '시간을 맞춰 한 번 길게 통화하기');

INSERT INTO balance_question_follow_ups (question_id, display_order, prompt) VALUES
    (21, 1, '가장 기억에 남는 여행은?'),
    (22, 1, '요즘 쉬는 날에 가장 자주 하는 일은?'),
    (22, 2, '친구에게 소개하고 싶은 동네 장소는?'),
    (23, 1, '어떤 연락을 받으면 기분이 좋아지나요?');
