package com.example.tlrag.application.service;

import com.example.tlrag.application.context.RequestContextHolder;
import com.example.tlrag.application.port.inbound.LawAnswerUseCase;
import com.example.tlrag.application.port.inbound.LawSearchUseCase;
import com.example.tlrag.application.port.outbound.AnswerLogPort;
import com.example.tlrag.application.port.outbound.AnswerModelPort;
import com.example.tlrag.domain.exception.DomainException;
import com.example.tlrag.domain.exception.LawErrorCode;
import com.example.tlrag.domain.model.AnswerLog;
import com.example.tlrag.domain.model.AnswerVerifier;
import com.example.tlrag.domain.model.LawAnswer;
import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.LawPrompt;
import com.example.tlrag.domain.model.ModelAnswer;
import com.example.tlrag.domain.model.QuestionLimits;
import com.example.tlrag.domain.model.RetrievedLaw;
import com.github.f4b6a3.uuid.UuidCreator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** Toàn bộ RAG: viết lại câu hỏi, tìm, hỏi model, kiểm tra, rồi lưu lại để soát về sau. */
@Slf4j
@Service
@RequiredArgsConstructor
public class LawAnswerService implements LawAnswerUseCase {

    // cho mỗi loại xe: khoảng 4 đoạn cho câu viết lại, 4 đoạn cho câu gốc
    private static final int SOURCES = 8;
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    private final LawSearchUseCase search;
    private final AnswerModelPort model;
    private final AnswerLogPort answers;
    private final QuestionLimits limits;
    private final Clock clock;

    @Override
    public Asked ask(String question, String subject) {
        var userId = RequestContextHolder.get().orElseThrow().userId();
        requireQuota(userId);
        var started = clock.instant();
        var retrieved = search.retrieve(question, subject, SOURCES);
        var answer = answer(question, retrieved);
        var id = UuidCreator.getTimeOrderedEpoch();
        save(new AnswerLog(id, userId, question, answer, retrieved.sources(),
                (int) Duration.between(started, clock.instant()).toMillis(), started));
        return new Asked(id, answer);
    }

    private LawAnswer answer(String question, RetrievedLaw retrieved) {
        var sources = retrieved.sources();
        if (sources.isEmpty()) {
            // không có gì để dựa vào thì không hỏi model, tránh nó trả lời bằng trí nhớ
            return new LawAnswer(LawAnswer.Status.NOT_FOUND, retrieved.rewritten(), List.of());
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

    private void requireQuota(String userId) {
        var today = LocalDate.now(clock.withZone(VIETNAM)).atStartOfDay(VIETNAM).toInstant();
        if (answers.countSince(userId, today) >= limits.dailyPerUser()
                || answers.countSince(today) >= limits.dailyTotal()) {
            throw new DomainException(LawErrorCode.QUESTION_LIMIT_REACHED, "Đã hết lượt hỏi hôm nay");
        }
    }

    private void save(AnswerLog entry) {
        try {
            answers.save(entry);
        } catch (RuntimeException e) {
            // đã tốn tiền có câu trả lời thì vẫn trả cho người hỏi, chỉ mất phần ghi nhận
            log.error("Could not save answer log {}", entry.id(), e);
        }
    }
}
