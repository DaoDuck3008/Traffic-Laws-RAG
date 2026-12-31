package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.application.port.outbound.AnswerLogPort;
import com.example.tlrag.domain.model.AnswerLog;
import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.AnswerLogEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class AnswerLogJpaAdapter implements AnswerLogPort {

    private final AnswerLogJpaRepository repository;

    @Override
    public void save(AnswerLog entry) {
        var entity = new AnswerLogEntity();
        entity.setId(entry.id());
        entity.setUserId(entry.userId());
        entity.setQuestion(entry.question());
        entity.setStatus(entry.answer().status().name());
        entity.setAnswer(entry.answer().text());
        entity.setRetrieved(entry.retrieved().stream().map(LawDetail::citation).toList());
        entity.setCited(entry.answer().citations().stream().map(LawDetail::citation).toList());
        entity.setDurationMs(entry.durationMs());
        entity.setCreatedAt(entry.createdAt());
        repository.save(entity);
    }

    @Override
    public long countSince(Instant from) {
        return repository.countByCreatedAtGreaterThanEqual(from);
    }

    @Override
    public long countSince(String userId, Instant from) {
        return repository.countByUserIdAndCreatedAtGreaterThanEqual(userId, from);
    }

    @Override
    public boolean rate(UUID answerId, String userId, boolean correct, String note) {
        return repository.findByIdAndUserId(answerId, userId).map(entity -> {
            entity.setCorrect(correct);
            entity.setFeedbackNote(note);
            repository.save(entity);
            return true;
        }).orElse(false);
    }
}
