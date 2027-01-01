CREATE TABLE events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    starts_at DATETIME(6) NOT NULL,
    ends_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_events_start (starts_at, id),
    CONSTRAINT ck_events_time_order CHECK (starts_at < ends_at)
);

CREATE TABLE event_open_campuses (
    event_id BIGINT NOT NULL,
    campus_key VARCHAR(20) NOT NULL,
    PRIMARY KEY (event_id, campus_key),
    CONSTRAINT fk_event_open_campuses_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
    CONSTRAINT ck_event_open_campuses_key CHECK (campus_key IN ('kangnam', 'khu', 'dongduk', 'inu', 'smu', 'hufs', 'erica'))
);

CREATE TABLE event_invitation_codes (
    code_hash VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    event_id BIGINT NOT NULL,
    registered_user_id BIGINT,
    registered_at DATETIME(6),
    PRIMARY KEY (code_hash),
    CONSTRAINT uk_event_invitation_account UNIQUE (event_id, registered_user_id),
    CONSTRAINT fk_event_invitation_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
    CONSTRAINT fk_event_invitation_user FOREIGN KEY (registered_user_id) REFERENCES users (id) ON DELETE SET NULL
);
