package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.LawAnswerUseCase;
import com.example.tlrag.application.port.inbound.LawSearchUseCase;
import com.example.tlrag.application.port.outbound.AnswerModelPort;
import com.example.tlrag.domain.model.AnswerVerifier;
import com.example.tlrag.domain.model.LawAnswer;
import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.LawPrompt;
import com.example.tlrag.domain.model.ModelAnswer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/** Toàn bộ RAG trong một method: viết lại câu hỏi, tìm, hỏi model, kiểm tra. */
@Slf4j
@Service
@RequiredArgsConstructor
public class LawAnswerService implements LawAnswerUseCase {

    // cho mỗi loại xe: khoảng 4 đoạn cho câu viết lại, 4 đoạn cho câu gốc
    private static final int SOURCES = 8;

    private final LawSearchUseCase search;
    private final AnswerModelPort model;

    @Override
    public LawAnswer ask(String question, String subject) {
        var retrieved = search.retrieve(question, subject, SOURCES);
        var sources = retrieved.sources();
        if (sources.isEmpty()) {
            // không có gì để dựa vào thì không hỏi model, tránh nó trả lời bằng trí nhớ
            return new LawAnswer(LawAnswer.Status.NOT_FOUND, retrieved.rewritten(), null, List.of());
        }
        var reply = model.answer(LawPrompt.build(question, retrieved.rewritten(), sources));
        var answer = AnswerVerifier.verify(reply, sources);
        // trả lời sai thì nhìn dòng này biết ngay lỗi ở khâu tìm hay khâu model
        log.info("Law ask: status={} retrieved={} cited={}", answer.status(),
                sources.stream().map(LawDetail::citation).toList(),
                reply.parts().stream().map(ModelAnswer.Part::sources).toList());
        if (answer.status() == LawAnswer.Status.UNVERIFIED) {
            log.warn("Law ask: rejected model answer: {}", reply.parts());
        }
        return answer;
    }
}
