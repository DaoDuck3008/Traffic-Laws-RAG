package com.example.tlrag.infrastructure.adapter.inbound.web.controller;

import com.example.tlrag.application.port.inbound.AnswerFeedbackUseCase;
import com.example.tlrag.application.port.inbound.LawAnswerUseCase;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.request.AskLawRequest;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.request.RateAnswerRequest;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.response.LawAnswerResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/law")
@RequiredArgsConstructor
public class LawAnswerController {

    private final LawAnswerUseCase lawAnswer;
    private final AnswerFeedbackUseCase feedback;

    @PostMapping("/ask")
    LawAnswerResponse ask(@Valid @RequestBody AskLawRequest request) {
        var asked = lawAnswer.ask(request.question(), request.subject());
        return LawAnswerResponse.from(asked.id(), asked.answer());
    }

    @PutMapping("/answers/{id}/feedback")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void rate(@PathVariable UUID id, @Valid @RequestBody RateAnswerRequest request) {
        feedback.rate(id, request.correct(), request.note());
    }
}
