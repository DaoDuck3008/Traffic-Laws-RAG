package com.example.tlrag.application.port.inbound;

import com.example.tlrag.domain.model.LawAnswer;

public interface LawAnswerUseCase {

    LawAnswer ask(String question, String subject);
}
