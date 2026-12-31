package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.ModelAnswer;

public interface AnswerModelPort {

    /** prompt gồm các đoạn luật và câu hỏi, xem LawPrompt. */
    ModelAnswer answer(String prompt);
}
