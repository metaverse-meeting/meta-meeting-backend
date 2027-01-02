CREATE TABLE group_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    campus_id BIGINT NOT NULL,
    stage VARCHAR(16) NOT NULL,
    round INT NOT NULL,
    stage_ends_at DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE group_session_members (
    group_session_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (group_session_id, user_id),
    CONSTRAINT fk_group_session_members_session
        FOREIGN KEY (group_session_id) REFERENCES group_sessions (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_session_members_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
