package com.example.tlrag.infrastructure.adapter.inbound.web.controller;

import com.example.tlrag.application.port.inbound.LawAnswerUseCase;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.request.AskLawRequest;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.response.LawAnswerResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/law")
@RequiredArgsConstructor
public class LawAnswerController {

    private final LawAnswerUseCase lawAnswer;

    @PostMapping("/ask")
    LawAnswerResponse ask(@Valid @RequestBody AskLawRequest request) {
        return LawAnswerResponse.from(lawAnswer.ask(request.question(), request.subject()));
    }
}
