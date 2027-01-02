CREATE TABLE instagram_connection_decisions (
    pair_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    first_user_id BIGINT NOT NULL,
    second_user_id BIGINT NOT NULL,
    decision_ends_at DATETIME(6) NOT NULL,
    closed BOOLEAN NOT NULL DEFAULT FALSE,
    first_accepted BOOLEAN,
    second_accepted BOOLEAN,
    first_instagram_id VARCHAR(30),
    second_instagram_id VARCHAR(30),
    PRIMARY KEY (pair_id),
    INDEX idx_instagram_decisions_deadline (closed, decision_ends_at),
    INDEX idx_instagram_decisions_first (first_user_id, closed),
    INDEX idx_instagram_decisions_second (second_user_id, closed),
    CONSTRAINT fk_instagram_decisions_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
    CONSTRAINT fk_instagram_decisions_first FOREIGN KEY (first_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_instagram_decisions_second FOREIGN KEY (second_user_id) REFERENCES users (id) ON DELETE CASCADE
);
