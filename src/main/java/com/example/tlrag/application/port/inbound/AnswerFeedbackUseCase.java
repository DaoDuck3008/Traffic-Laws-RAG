package com.example.tlrag.application.port.inbound;

import java.util.UUID;

public interface AnswerFeedbackUseCase {

    /** Gửi lại thì ghi đè đánh giá cũ. */
    void rate(UUID answerId, boolean correct, String note);
}
