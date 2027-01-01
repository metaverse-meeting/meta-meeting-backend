CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    nickname VARCHAR(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci NOT NULL,
    school_domain VARCHAR(253) NOT NULL,
    university VARCHAR(253) NOT NULL,
    gender VARCHAR(16) NOT NULL,
    birth_date DATE NOT NULL,
    major VARCHAR(50) NOT NULL,
    mbti VARCHAR(4),
    introduction VARCHAR(100),
    avatar_code VARCHAR(32) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_nickname UNIQUE (nickname)
);

CREATE TABLE user_auth_sessions (
    id VARCHAR(36) NOT NULL,
    user_id BIGINT NOT NULL,
    refresh_token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_auth_sessions_refresh_token UNIQUE (refresh_token_hash),
    CONSTRAINT fk_user_auth_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_user_auth_sessions_user_expiry (user_id, expires_at)
);

CREATE TABLE used_signup_tokens (
    id VARCHAR(36) NOT NULL,
    PRIMARY KEY (id)
);
