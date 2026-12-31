package com.example.tlrag.domain.model;

/** Mỗi câu hỏi tốn tiền gọi model. total chặn trường hợp một người lấy nhiều token. */
public record QuestionLimits(int dailyPerUser, int dailyTotal) {
}
