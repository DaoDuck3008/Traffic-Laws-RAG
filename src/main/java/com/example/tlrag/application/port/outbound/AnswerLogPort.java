package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.AnswerLog;

import java.time.Instant;

public interface AnswerLogPort {

    void save(AnswerLog entry);

    long countSince(Instant from);

    long countSince(String userId, Instant from);
}
