CREATE TABLE app_user (
    id            BINARY(16)   NOT NULL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    enabled       BOOLEAN      NOT NULL,
    failed_logins INT          NOT NULL,
    locked_until  TIMESTAMP(6) NULL,
    created_at    TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_app_user_username UNIQUE (username)
);

CREATE TABLE refresh_token (
    id         BINARY(16)   NOT NULL PRIMARY KEY,
    user_id    BINARY(16)   NOT NULL,
    -- mọi token sinh ra từ một lần đăng nhập có chung family, để hủy cả phiên khi nghi bị đánh cắp
    family_id  BINARY(16)   NOT NULL,
    -- chỉ lưu bản băm: lộ database cũng không lấy được token để dùng
    token_hash CHAR(64)     NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    used_at    TIMESTAMP(6) NULL,
    revoked_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT uk_refresh_token_hash UNIQUE (token_hash),
    INDEX ix_refresh_token_family (family_id)
);
