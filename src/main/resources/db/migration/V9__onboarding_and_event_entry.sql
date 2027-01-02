-- 기존 비밀번호 가입 계정은 종전의 닉네임 제약을 유지한다.
ALTER TABLE users
    MODIFY password_hash VARCHAR(100) NULL,
    MODIFY birth_date DATE NULL,
    ADD reported_age INT,
    ADD ideal VARCHAR(50),
    ADD CONSTRAINT ck_users_age CHECK (birth_date IS NOT NULL OR (reported_age IS NOT NULL AND reported_age >= 19)),
    DROP INDEX uk_users_nickname,
    ADD legacy_nickname VARCHAR(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci
        GENERATED ALWAYS AS (IF(password_hash IS NULL, NULL, nickname)) VIRTUAL,
    ADD CONSTRAINT uk_users_nickname UNIQUE (legacy_nickname),
    ADD INDEX idx_users_nickname (nickname);

ALTER TABLE events
    ADD entry_closes_at DATETIME(6),
    ADD CONSTRAINT ck_events_entry_time CHECK (entry_closes_at BETWEEN starts_at AND ends_at);

ALTER TABLE event_invitation_codes
    ADD nickname VARCHAR(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci,
    ADD microphone VARCHAR(16);

UPDATE event_invitation_codes i JOIN users u ON u.id = i.registered_user_id
SET i.nickname = u.nickname;

ALTER TABLE event_invitation_codes
    ADD CONSTRAINT uk_event_nickname UNIQUE (event_id, nickname);

-- V8에서 생성한 기존 방은 소속 행사를 추정하지 않는다. 새 방은 대기방의 행사 ID로 시작한다.
ALTER TABLE group_sessions
    ADD event_id BIGINT,
    ADD CONSTRAINT fk_group_sessions_event FOREIGN KEY (event_id) REFERENCES events (id);
