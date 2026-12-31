package com.example.tlrag.application.port.inbound;

import com.example.tlrag.domain.model.LawAnswer;

import java.util.UUID;

public interface LawAnswerUseCase {

    Asked ask(String question, String subject);

    /** id dùng để gửi đánh giá cho câu trả lời này. */
    record Asked(UUID id, LawAnswer answer) {
    }
}
