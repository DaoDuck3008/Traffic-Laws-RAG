package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.AnswerLog;

import java.time.Instant;
import java.util.UUID;

public interface AnswerLogPort {

    void save(AnswerLog entry);

    long countSince(Instant from);

    long countSince(String userId, Instant from);

    /** Chỉ người đã hỏi mới đánh giá được, trả về false nếu không có câu trả lời đó. */
    boolean rate(UUID answerId, String userId, boolean correct, String note);
}
