CREATE TABLE reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reporter_id BIGINT,
    target_user_id BIGINT,
    context_type VARCHAR(16) NOT NULL,
    context_id VARCHAR(64) NOT NULL,
    reason VARCHAR(50) NOT NULL,
    detail VARCHAR(1000),
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_reports_target FOREIGN KEY (target_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_reports_context CHECK (context_type IN ('PLAZA_CHAT', 'WHISPER', 'GROUP', 'PAIR'))
);

CREATE TABLE report_whisper_messages (
    report_id BIGINT NOT NULL,
    message_order INT NOT NULL,
    sender_id BIGINT,
    content VARCHAR(300) NOT NULL,
    sent_at DATETIME(6) NOT NULL,
    PRIMARY KEY (report_id, message_order),
    CONSTRAINT fk_report_messages_report FOREIGN KEY (report_id) REFERENCES reports (id) ON DELETE CASCADE,
    CONSTRAINT fk_report_messages_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE inquiries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT,
    content VARCHAR(2000) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_inquiries_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
);
