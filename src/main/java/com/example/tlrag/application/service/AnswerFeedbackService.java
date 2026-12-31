package com.example.tlrag.application.service;

import com.example.tlrag.application.context.RequestContextHolder;
import com.example.tlrag.application.exception.ResourceNotFoundException;
import com.example.tlrag.application.port.inbound.AnswerFeedbackUseCase;
import com.example.tlrag.application.port.outbound.AnswerLogPort;
import com.example.tlrag.domain.exception.LawErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AnswerFeedbackService implements AnswerFeedbackUseCase {

    private final AnswerLogPort answers;

    @Override
    @Transactional
    public void rate(UUID answerId, boolean correct, String note) {
        var userId = RequestContextHolder.get().orElseThrow().userId();
        if (!answers.rate(answerId, userId, correct, note == null || note.isBlank() ? null : note.strip())) {
            throw new ResourceNotFoundException(LawErrorCode.ANSWER_NOT_FOUND, "Không tìm thấy câu trả lời");
        }
    }
}
