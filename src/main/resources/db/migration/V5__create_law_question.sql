-- các cách hỏi đời thường do model viết sẵn cho từng đoạn, người đọc sửa hoặc xóa được
CREATE TABLE law_question (
    id         BINARY(16)   NOT NULL PRIMARY KEY,
    chunk_id   BINARY(16)   NOT NULL,
    question   VARCHAR(300) COLLATE utf8mb4_0900_as_cs NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_law_question_chunk FOREIGN KEY (chunk_id) REFERENCES law_chunk (id),
    CONSTRAINT uk_law_question UNIQUE (chunk_id, question)
);
