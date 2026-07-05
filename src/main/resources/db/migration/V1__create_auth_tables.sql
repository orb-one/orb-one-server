CREATE TABLE `user` (
    id CHAR(36) NOT NULL,
    username VARCHAR(255) NOT NULL,
    nickname VARCHAR(50) NULL,
    hashed_passphrase VARCHAR(100) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_username UNIQUE (username)
);

CREATE TABLE refresh_token (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    token_hash VARCHAR(255) NOT NULL,
    token_family_id CHAR(36) NOT NULL,
    expires_at DATETIME NOT NULL,
    revoked_at DATETIME NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_token_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_token_user
        FOREIGN KEY (user_id)
        REFERENCES `user` (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_refresh_token_user_id
    ON refresh_token (user_id);

CREATE INDEX idx_refresh_token_token_family_id
    ON refresh_token (token_family_id);

CREATE INDEX idx_refresh_token_expires_at
    ON refresh_token (expires_at);
