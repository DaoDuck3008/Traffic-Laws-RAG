CREATE TABLE law_document (
    id             BINARY(16)    NOT NULL PRIMARY KEY,
    code           VARCHAR(50)   NOT NULL,
    title          VARCHAR(500)  NOT NULL,
    issued_date    DATE          NOT NULL,
    effective_from DATE          NOT NULL,
    source_url     VARCHAR(1000),
    created_at     TIMESTAMP(6)  NOT NULL,
    CONSTRAINT uk_law_document_code UNIQUE (code)
);

CREATE TABLE law_chunk (
    id             BINARY(16)   NOT NULL PRIMARY KEY,
    document_id    BINARY(16)   NOT NULL,
    -- VI_PHAM, BO_SUNG (tước bằng, trừ điểm), sau này QUY_TAC, BIEN_BAO
    chunk_type     VARCHAR(20)  NOT NULL,
    -- chuỗi trích dẫn, ví dụ "Điểm c khoản 7 Điều 7"
    citation       VARCHAR(100) NOT NULL,
    -- để trống được vì biển báo không có Điều, Khoản
    article        INT,
    clause         INT,
    point          VARCHAR(5),
    content        TEXT         NOT NULL,
    context        TEXT         NOT NULL,
    subjects       JSON         NOT NULL,
    effective_from DATE         NOT NULL,
    effective_to   DATE,
    created_at     TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_law_chunk_document FOREIGN KEY (document_id) REFERENCES law_document (id),
    -- khóa theo citation vì point có thể NULL; effective_from cho phép giữ bản cũ khi văn bản bị sửa
    CONSTRAINT uk_law_chunk_citation UNIQUE (document_id, citation, effective_from)
);

CREATE TABLE law_penalty (
    chunk_id           BINARY(16) NOT NULL PRIMARY KEY,
    fine_min           BIGINT,
    fine_max           BIGINT,
    points_deducted    INT,
    suspend_min_months INT,
    suspend_max_months INT,
    -- hình phạt không quy ra số, ví dụ tịch thu phương tiện hoặc thiết bị
    extra_penalty      VARCHAR(500),
    CONSTRAINT fk_law_penalty_chunk FOREIGN KEY (chunk_id) REFERENCES law_chunk (id)
);
