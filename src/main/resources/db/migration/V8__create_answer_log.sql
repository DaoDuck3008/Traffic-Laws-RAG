-- câu hỏi thật và đánh giá của người dùng, để biết hệ thống sai ở đâu
CREATE TABLE answer_log (
    id            BINARY(16)    NOT NULL PRIMARY KEY,
    user_id       VARCHAR(100)  NOT NULL,
    question      VARCHAR(500)  NOT NULL,
    status        VARCHAR(20)   NOT NULL,
    answer        TEXT,
    -- các đoạn tìm được và các đoạn được trích: so hai cột này biết sai ở khâu tìm hay khâu trả lời
    retrieved     JSON          NOT NULL,
    cited         JSON          NOT NULL,
    duration_ms   INT           NOT NULL,
    correct       BOOLEAN,
    feedback_note VARCHAR(500),
    created_at    TIMESTAMP(6)  NOT NULL,
    INDEX ix_answer_log_created (created_at),
    INDEX ix_answer_log_user (user_id, created_at)
);
