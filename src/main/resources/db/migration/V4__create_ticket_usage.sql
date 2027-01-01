CREATE TABLE ticket_daily_balances (
    user_id BIGINT NOT NULL,
    ticket_date DATE NOT NULL,
    used_count SMALLINT NOT NULL,
    PRIMARY KEY (user_id, ticket_date),
    CONSTRAINT fk_ticket_daily_balances_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_ticket_daily_balances_count CHECK (used_count BETWEEN 0 AND 3)
);

CREATE TABLE ticket_usages (
    user_id BIGINT NOT NULL,
    session_id BIGINT NOT NULL,
    ticket_date DATE NOT NULL,
    refunded BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (user_id, session_id),
    CONSTRAINT fk_ticket_usages_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
