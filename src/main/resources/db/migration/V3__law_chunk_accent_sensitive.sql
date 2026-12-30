-- collation mặc định không phân biệt dấu nên coi "Điểm d" và "Điểm đ" là một
ALTER TABLE law_chunk
    MODIFY citation VARCHAR(100) COLLATE utf8mb4_0900_as_cs NOT NULL,
    MODIFY point VARCHAR(5) COLLATE utf8mb4_0900_as_cs;
