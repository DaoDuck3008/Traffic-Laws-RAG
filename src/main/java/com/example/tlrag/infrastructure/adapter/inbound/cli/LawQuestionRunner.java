package com.example.tlrag.infrastructure.adapter.inbound.cli;

import com.example.tlrag.application.port.inbound.LawQuestionUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
// sau khi nạp luật, trước khi đánh index
@Order(3)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.law-questions.enabled", havingValue = "true")
class LawQuestionRunner implements ApplicationRunner {

    private final LawQuestionUseCase lawQuestion;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Law questions: generated for {} chunks", lawQuestion.generateMissing());
    }
}
